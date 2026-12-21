package com.weatherwise.weatheralertservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.weatheralertservice.event.PreferencesUpdatedEvent;
import com.weatherwise.weatheralertservice.model.UserPreferenceCache;
import com.weatherwise.weatheralertservice.repository.UserPreferenceCacheRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Consommateur asynchrone RabbitMQ de la queue "preferences.updated" (user-preferences-service).
 * Met a jour le cache local des preferences (notificationsEnabled, langue, canal, unites).
 *
 * Lit directement le corps UTF-8 de Message afin d'accepter aussi bien le String JSON (text/plain)
 * publie par user-preferences-service qu'un message application/json publie depuis RabbitMQ UI.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PreferencesUpdatedListener {

    private final ObjectMapper objectMapper;
    private final UserPreferenceCacheRepository preferenceCacheRepository;

    @RabbitListener(queues = "${weatherwise.rabbitmq.queue.preferences-updated:preferences.updated}")
    public void handlePreferencesUpdated(Message message) {
        if (message == null || message.getBody() == null || message.getBody().length == 0) {
            log.warn("[RabbitMQ] Evenement preferences.updated ignore : corps vide.");
            return;
        }
        String raw = new String(message.getBody(), StandardCharsets.UTF_8).trim();
        PreferencesUpdatedEvent event = parseEvent(raw);
        if (event == null || event.userId() == null || event.userId().isBlank()) {
            log.warn("[RabbitMQ] Evenement preferences.updated ignore : userId manquant ou JSON invalide.");
            return;
        }

        UserPreferenceCache cache = new UserPreferenceCache(
                event.userId().trim(),
                event.notificationsEnabled(),
                event.language(),
                event.temperatureUnit(),
                event.windSpeedUnit(),
                event.notificationChannel(),
                Instant.now()
        );
        preferenceCacheRepository.save(cache);
        log.info("[RabbitMQ] preferences.updated traite (userId='{}', notificationsEnabled={}, lang={}, tempUnit={}, windUnit={}, channel={}).",
                cache.getUserId(), cache.isNotificationsEnabled(), cache.getLanguage(),
                cache.getTemperatureUnit(), cache.getWindSpeedUnit(), cache.getNotificationChannel());
    }

    private PreferencesUpdatedEvent parseEvent(String raw) {
        try {
            if (raw.startsWith("\"") && raw.endsWith("\"")) {
                raw = objectMapper.readValue(raw, String.class);
            }
            return objectMapper.readValue(raw, PreferencesUpdatedEvent.class);
        } catch (Exception ex) {
            log.warn("[RabbitMQ] Impossible de parser preferences.updated : {}", ex.getMessage());
            return null;
        }
    }
}
