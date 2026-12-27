package com.weatherwise.trip.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.trip.messaging.event.TripEnvironmentalDataUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Producer de TripEnvironmentalDataUpdated, avec confirmation du broker. */
@Component
public class TripEnvironmentProducer {

    private static final Logger log = LoggerFactory.getLogger(TripEnvironmentProducer.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final MessagingProperties properties;

    public TripEnvironmentProducer(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper,
                                   MessagingProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public void publish(TripEnvironmentalDataUpdatedEvent event) {
        Message message;
        try {
            message = MessageBuilder.withBody(objectMapper.writeValueAsBytes(event))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                    .build();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation impossible", e);
        }

        CorrelationData correlation = new CorrelationData(UUID.randomUUID().toString());
        rabbitTemplate.send(properties.exchange(), properties.tripEnvironmentRoutingKey(), message, correlation);
        try {
            CorrelationData.Confirm confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.isAck() || correlation.getReturned() != null) {
                throw new AmqpException("Publication refusée ou non routée : tripId=" + event.tripId());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Publication interrompue", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new AmqpException("Pas de confirmation de RabbitMQ", e);
        }
        log.info("[RabbitMQ] Publié TripEnvironmentalDataUpdated : tripId={}, ville={}, aqi={}",
                event.tripId(), event.city(), event.aqi());
    }
}
