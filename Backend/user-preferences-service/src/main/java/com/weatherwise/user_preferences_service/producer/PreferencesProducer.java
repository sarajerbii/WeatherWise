package com.weatherwise.user_preferences_service.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.user_preferences_service.config.RabbitMQConfig;
import com.weatherwise.user_preferences_service.dto.PreferencesUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class PreferencesProducer {

    private static final Logger log = LoggerFactory.getLogger(PreferencesProducer.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public PreferencesProducer(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public void envoyerPreferencesModifiees(PreferencesUpdatedEvent event) {
        try {

            String message = objectMapper.writeValueAsString(event);

            rabbitTemplate.convertAndSend(RabbitMQConfig.PREFERENCES_UPDATED_QUEUE, message);

            log.info("Evenement envoye a RabbitMQ [{}] : {}", RabbitMQConfig.PREFERENCES_UPDATED_QUEUE, message);
        } catch (JsonProcessingException | AmqpException e) {
            // Les preferences sont deja enregistrees : une panne de RabbitMQ ne doit pas faire echouer la requete
            log.error("Impossible de publier {} : {}", RabbitMQConfig.PREFERENCES_UPDATED_QUEUE, e.getMessage());
        }
    }
}
