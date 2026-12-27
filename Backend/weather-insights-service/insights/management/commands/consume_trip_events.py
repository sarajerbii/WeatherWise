"""
Consumer RabbitMQ de TripEnvironmentalDataUpdated.

    python manage.py consume_trip_events [--once]

Processus dedie (pas un thread du serveur web). Ack apres traitement reussi ; message invalide ou en
echec de traitement -> republie dans la queue d'erreurs puis ack (pas de boucle infinie). Reconnexion
automatique si le broker tombe.
"""
import json
import logging
import os
import time

import pika
from django.core.management.base import BaseCommand
from django.db import close_old_connections

from insights.trip_events import InvalidTripEvent, process_trip_event

log = logging.getLogger("insights.consumer")


def _env(name, default):
    return os.environ.get(name, default)


class Command(BaseCommand):
    help = "Consomme TripEnvironmentalDataUpdated depuis RabbitMQ et enregistre les resultats."

    def add_arguments(self, parser):
        parser.add_argument("--once", action="store_true", help="Quitte quand la queue est vide (tests).")

    def handle(self, *args, **opts):
        logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s %(message)s")
        self.exchange = _env("RABBITMQ_ENVIRONMENT_EXCHANGE", "weatherwise.environment.exchange")
        self.queue = _env("RABBITMQ_INSIGHTS_QUEUE", "weather-insights-trip-queue")
        self.routing_key = _env("RABBITMQ_TRIP_ENVIRONMENT_ROUTING_KEY", "trip.environment.updated")
        self.error_queue = _env("RABBITMQ_INSIGHTS_ERROR_QUEUE", "weather-insights-trip-errors")
        params = pika.ConnectionParameters(
            host=_env("RABBITMQ_HOST", "localhost"), port=int(_env("RABBITMQ_PORT", "5672")),
            credentials=pika.PlainCredentials(_env("RABBITMQ_USER", "guest"), _env("RABBITMQ_PASSWORD", "guest")),
            heartbeat=30, blocked_connection_timeout=30)
        while True:
            try:
                self._consume(params, opts["once"])
                return
            except (pika.exceptions.AMQPConnectionError, pika.exceptions.AMQPChannelError) as exc:
                log.warning("RabbitMQ indisponible (%s) : nouvelle tentative dans 5 s", exc)
                time.sleep(5)
            except KeyboardInterrupt:
                log.info("Arret demande")
                return

    def _consume(self, params, once):
        conn = pika.BlockingConnection(params)
        ch = conn.channel()
        ch.exchange_declare(self.exchange, exchange_type="direct", durable=True)
        ch.queue_declare(self.queue, durable=True)
        ch.queue_bind(self.queue, self.exchange, self.routing_key)
        ch.queue_declare(self.error_queue, durable=True)
        ch.basic_qos(prefetch_count=10)
        log.info("En ecoute sur %s (exchange=%s, cle=%s)", self.queue, self.exchange, self.routing_key)
        if once:
            while True:
                method, props, body = ch.basic_get(self.queue, auto_ack=False)
                if method is None:
                    break
                self._handle(ch, method, body)
            conn.close()
            return
        ch.basic_consume(self.queue, lambda c, m, p, b: self._handle(c, m, b))
        try:
            ch.start_consuming()
        finally:
            if conn.is_open:
                conn.close()

    def _handle(self, ch, method, body):
        close_old_connections()
        try:
            payload = json.loads(body)
            obj, created = process_trip_event(payload)
            log.info("%s : trip=%s ville=%s aqi=%s risque=%s", "Traite" if created else "Doublon ignore",
                     obj.trip_id, obj.city_name, obj.aqi, obj.risk_level)
        except (InvalidTripEvent, ValueError) as exc:
            log.warning("Message invalide -> %s : %s", self.error_queue, exc)
            self._to_error_queue(ch, body)
        except Exception:
            log.exception("Echec de traitement -> %s", self.error_queue)
            self._to_error_queue(ch, body)
        finally:
            ch.basic_ack(method.delivery_tag)

    def _to_error_queue(self, ch, body):
        ch.basic_publish("", self.error_queue, body, pika.BasicProperties(delivery_mode=2))
