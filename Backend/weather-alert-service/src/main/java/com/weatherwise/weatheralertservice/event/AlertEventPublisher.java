package com.weatherwise.weatheralertservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie les {@link AlertEvent} vers RabbitMQ après validation en base (AFTER_COMMIT).
 * Un échec de publication est journalisé sans bloquer la transaction métier.
 */
@Component
public class AlertEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AlertEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String triggeredRoutingKey;
    private final String resolvedRoutingKey;

    public AlertEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchange,
            @Value("${weatherwise.rabbitmq.routing-key.alert-triggered:alert.triggered}") String triggeredRoutingKey,
            @Value("${weatherwise.rabbitmq.routing-key.alert-resolved:alert.resolved}") String resolvedRoutingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.triggeredRoutingKey = triggeredRoutingKey;
        this.resolvedRoutingKey = resolvedRoutingKey;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAlertEvent(AlertEvent event) {
        String routingKey = switch (event.type()) {
            case TRIGGERED -> triggeredRoutingKey;
            case RESOLVED -> resolvedRoutingKey;
        };
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("Événement {} publié (routingKey={}, alertId={}, cityId={})",
                    event.type(), routingKey, event.alertId(), event.cityId());
        } catch (Exception ex) {
            log.error("Impossible de publier {} vers RabbitMQ (alertId={}, cityId={}): {}",
                    event.type(), event.alertId(), event.cityId(), ex.getMessage(), ex);
        }
    }
}
