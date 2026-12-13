package com.weatherwise.airquality.consumer;

import com.weatherwise.airquality.event.FavoriteAddedEvent;
import com.weatherwise.airquality.model.ProcessedEvent;
import com.weatherwise.airquality.repository.ProcessedEventRepository;
import com.weatherwise.airquality.service.AirQualityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

// CONSOMMATEUR ASYNCHRONE : une ville vient d'être ajoutée aux favoris
// -> je récupère tout de suite sa première mesure de qualité de l'air
@Component
public class FavoriteAddedListener {

    private static final Logger log = LoggerFactory.getLogger(FavoriteAddedListener.class);

    private final AirQualityService service;
    private final ProcessedEventRepository processedEvents;

    public FavoriteAddedListener(AirQualityService service, ProcessedEventRepository processedEvents) {
        this.service = service;
        this.processedEvents = processedEvents;
    }

    @RabbitListener(queues = "${weatherwise.rabbitmq.queue.favorite-added:air-quality.favorite.added.queue}")
    public void handleFavoriteAdded(FavoriteAddedEvent event) {
        log.info("Réception FavoriteAdded (eventId={}, cityId={}, name={})",
                event.eventId(), event.cityId(), event.name());

        // Message incomplet : inutile de réessayer
        if (event.cityId() == null || event.latitude() == null || event.longitude() == null) {
            log.warn("Événement ignoré : cityId ou coordonnées manquants");
            return;
        }

        // Idempotence : si cet événement a déjà été traité, on ne refait rien
        if (event.eventId() != null && processedEvents.existsById(event.eventId())) {
            log.info("Événement {} déjà traité, ignoré", event.eventId());
            return;
        }

        // Si une exception est levée ici, Spring réessaie 3 fois puis envoie le message en DLQ
        service.refreshFromExternalApi(event.cityId(), event.name(), event.latitude(), event.longitude());

        if (event.eventId() != null) {
            processedEvents.save(new ProcessedEvent(event.eventId(), event.cityId(), Instant.now()));
        }
    }
}
