package com.weatherwise.weatheralertservice.messaging;

import com.weatherwise.weatheralertservice.event.AlertResolvedEvent;
import com.weatherwise.weatheralertservice.event.AlertTriggeredEvent;
import com.weatherwise.weatheralertservice.event.AlertTriggeredMessage;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

/**
 * Producteur asynchrone RabbitMQ : publie "alert.triggered" (nouvelle alerte) et "alert.resolved"
 * (alerte cloturee) sur l'exchange partage "weatherwise.events" apres le commit en base,
 * pour les autres microservices (ex. city-favorites-service).
 *
 * Ne bloque jamais la creation de l'alerte ni l'envoi d'e-mail si RabbitMQ est desactive ou indisponible.
 */
@Component
@Slf4j
public class AlertEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final WeatherAlertRepository alertRepository;
    private final boolean rabbitmqEnabled;
    private final String exchange;
    private final String routingKey;
    private final String resolvedRoutingKey;

    public AlertEventPublisher(
            RabbitTemplate rabbitTemplate,
            WeatherAlertRepository alertRepository,
            @Value("${app.rabbitmq.enabled:false}") boolean rabbitmqEnabled,
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchange,
            @Value("${weatherwise.rabbitmq.routing-key.alert-triggered:alert.triggered}") String routingKey,
            @Value("${weatherwise.rabbitmq.routing-key.alert-resolved:alert.resolved}") String resolvedRoutingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.alertRepository = alertRepository;
        this.rabbitmqEnabled = rabbitmqEnabled;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.resolvedRoutingKey = resolvedRoutingKey;
    }

    @Async
    @TransactionalEventListener
    public void onAlertTriggered(AlertTriggeredEvent event) {
        publish(event.alertId(), "AlertTriggered", routingKey);
    }

    @Async
    @TransactionalEventListener
    public void onAlertResolved(AlertResolvedEvent event) {
        publish(event.alertId(), "AlertResolved", resolvedRoutingKey);
    }

    private void publish(Long alertId, String eventType, String key) {
        if (!rabbitmqEnabled) {
            return;
        }
        WeatherAlert alert = alertRepository.findById(alertId).orElse(null);
        if (alert == null || alert.getRule() == null) {
            return;
        }
        AlertRule rule = alert.getRule();
        AlertTriggeredMessage message = new AlertTriggeredMessage(
                UUID.randomUUID().toString(),
                eventType,
                alert.getId(),
                rule.getId(),
                rule.getName(),
                rule.getCityId(),
                rule.getCityName(),
                rule.getParameter(),
                alert.getSeverity(),
                alert.getMeasuredValue(),
                rule.getThreshold(),
                alert.getMessage(),
                alert.getTriggeredAt() != null ? alert.getTriggeredAt().toString() : null,
                alert.getExpiresAt() != null ? alert.getExpiresAt().toString() : null
        );
        try {
            rabbitTemplate.convertAndSend(exchange, key, message);
            log.info("[RabbitMQ] {} publie (eventId={}, alertId={}, city='{}', param={}).",
                    key, message.eventId(), message.alertId(), message.cityName(), message.parameter());
        } catch (AmqpException ex) {
            log.warn("[RabbitMQ] Echec de publication {} (alertId={}) : {}",
                    key, alert.getId(), ex.getMessage());
        }
    }
}
