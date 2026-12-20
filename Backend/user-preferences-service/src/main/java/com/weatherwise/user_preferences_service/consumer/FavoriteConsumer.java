package com.weatherwise.user_preferences_service.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.user_preferences_service.config.RabbitMQConfig;
import com.weatherwise.user_preferences_service.dto.FavoriteAddedEvent;
import com.weatherwise.user_preferences_service.service.UserPreferenceService;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class FavoriteConsumer {

    private static final Logger log = LoggerFactory.getLogger(FavoriteConsumer.class);

    private final UserPreferenceService service;
    private final ObjectMapper objectMapper;

    public FavoriteConsumer(UserPreferenceService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    // Cette méthode écoute automatiquement la queue.
    // City & Favorites envoie un message JSON (content-type application/json) : on lit le corps brut
    // (Message) puis on le convertit nous-mêmes, au lieu d'un paramètre String comme dans l'atelier.
    @RabbitListener(queues = RabbitMQConfig.FAVORITE_ADDED_QUEUE)
    public void recevoirFavoriAjoute(Message message) {
        String json = new String(message.getBody(), StandardCharsets.UTF_8);
        log.info("Message recu [{}] : {}", RabbitMQConfig.FAVORITE_ADDED_QUEUE, json);

        FavoriteAddedEvent event;
        try {
            event = objectMapper.readValue(json, FavoriteAddedEvent.class);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            // Message illisible : on l'ignore (le relancer en boucle ne servirait a rien)
            log.error("Message illisible ignore : {}", e.getMessage());
            return;
        }

        if (event.userId() == null || event.userId().isBlank() || event.cityId() == null) {
            log.error("Message incomplet ignore (userId et cityId sont obligatoires) : {}", json);
            return;
        }

        service.applyFavoriteAdded(event.userId(), event.cityId());
    }
}
