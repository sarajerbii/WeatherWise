package com.weatherwise.airquality.producer;

import com.weatherwise.airquality.event.AirQualityEvent;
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

    public AirQualityEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchange,
            @Value("${weatherwise.rabbitmq.routing-key.air-quality-degraded:airquality.degraded}") String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    public void publishDegraded(AirQualityEvent event) {
        rabbitTemplate.convertAndSend(exchange, routingKey, event);
        log.info("Événement AirQuality publié (routingKey={}, cityId={}, aqi={})",
                routingKey, event.cityId(), event.aqiValue());
    }
}
