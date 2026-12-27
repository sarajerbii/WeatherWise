package com.weatherwise.airquality.producer;

import com.weatherwise.airquality.event.AirQualityEvent;
import com.weatherwise.airquality.event.AirQualityUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// PRODUCTEUR ASYNCHRONE : je publie sur l'exchange partagé, sans attendre de réponse
@Component
public class AirQualityEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AirQualityEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;
    private final String environmentExchange;
    private final String updatedRoutingKey;

    public AirQualityEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchange,
            @Value("${weatherwise.rabbitmq.routing-key.air-quality-degraded:airquality.degraded}") String routingKey,
            @Value("${weatherwise.rabbitmq.environment-exchange:weatherwise.environment.exchange}") String environmentExchange,
            @Value("${weatherwise.rabbitmq.routing-key.air-quality-updated:air.quality.updated}") String updatedRoutingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.environmentExchange = environmentExchange;
        this.updatedRoutingKey = updatedRoutingKey;
    }

    /** Chaque nouvelle mesure, pour le Trip-Planner-Service. */
    public void publishUpdated(AirQualityUpdatedEvent event) {
        rabbitTemplate.convertAndSend(environmentExchange, updatedRoutingKey, event);
        log.info("Événement AirQualityUpdated publié (routingKey={}, city={}, aqi={})",
                updatedRoutingKey, event.city(), event.aqi());
    }

    public void publishDegraded(AirQualityEvent event) {
        rabbitTemplate.convertAndSend(exchange, routingKey, event);
        log.info("Événement AirQuality publié (routingKey={}, cityId={}, aqi={})",
                routingKey, event.cityId(), event.aqiValue());
    }
}
