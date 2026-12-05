package com.weatherwise.airquality.producer;

import com.weatherwise.airquality.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

// PRODUCTEUR ASYNCHRONE : j'envoie un message dans RabbitMQ sans attendre de réponse
@Service
public class AirQualityProducer {

    private final RabbitTemplate rabbitTemplate;

    public AirQualityProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerAlerte(String message) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.AIR_QUALITY_QUEUE, message);
        System.out.println("Alerte envoyée à RabbitMQ : " + message);
    }
}
