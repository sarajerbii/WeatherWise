package com.weatherwise.trip.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.trip.messaging.event.AirQualityUpdatedEvent;
import com.weatherwise.trip.messaging.event.TripEnvironmentalDataUpdatedEvent;
import com.weatherwise.trip.service.TripEnvironmentService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Consumer de AirQualityUpdated. */
@Component
public class AirQualityListener {

    private static final Logger log = LoggerFactory.getLogger(AirQualityListener.class);

    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final TripEnvironmentService service;
    private final TripEnvironmentProducer producer;
    private final MessageRecoverer recoverer;

    public AirQualityListener(ObjectMapper objectMapper, Validator validator, TripEnvironmentService service,
                              TripEnvironmentProducer producer, MessageRecoverer recoverer) {
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.service = service;
        this.producer = producer;
        this.recoverer = recoverer;
    }

    @RabbitListener(queues = "${weatherwise.rabbit.air-quality-queue}")
    public void onMessage(Message message) {
        AirQualityUpdatedEvent event;
        try {
            event = objectMapper.readValue(message.getBody(), AirQualityUpdatedEvent.class);
        } catch (IOException e) {
            reject(message, "JSON illisible : " + e.getMessage());
            return;
        }
        if (event == null) {
            reject(message, "message vide");
            return;
        }
        Set<ConstraintViolation<AirQualityUpdatedEvent>> violations = validator.validate(event);
        if (!violations.isEmpty()) {
            reject(message, violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .collect(Collectors.joining(", ")));
            return;
        }
        log.info("[RabbitMQ] Reçu AirQualityUpdated : ville={}, aqi={}, date={}",
                event.city(), event.aqi(), event.timestamp());

        // La transaction est validée au retour de apply() : on publie seulement après le commit.
        List<TripEnvironmentalDataUpdatedEvent> outgoing = service.apply(event);
        outgoing.forEach(producer::publish);
    }

    /** Erreur définitive : aucun nouvel essai, le message part dans la queue d'erreurs. */
    private void reject(Message message, String reason) {
        log.warn("[RabbitMQ] Message invalide envoyé en queue d'erreurs : {}", reason);
        recoverer.recover(message, new IllegalArgumentException(reason));
    }
}
