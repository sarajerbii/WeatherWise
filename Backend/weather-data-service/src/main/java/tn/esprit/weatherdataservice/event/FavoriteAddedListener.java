package tn.esprit.weatherdataservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.weatherdataservice.service.WeatherCacheService;

/**
 * Consomme les événements {@code favorite.added} depuis la file propre à Weather-Data-Service.
 */
@Component
public class FavoriteAddedListener {

    private static final Logger log = LoggerFactory.getLogger(FavoriteAddedListener.class);

    private final WeatherCacheService weatherCacheService;

    public FavoriteAddedListener(WeatherCacheService weatherCacheService) {
        this.weatherCacheService = weatherCacheService;
    }

    @RabbitListener(queues = "${weatherwise.rabbitmq.queue.favorite-added:weather-data.favorite.added.queue}")
    public void handleFavoriteAdded(FavoriteAddedEvent event) {
        log.info("Réception FavoriteAdded (eventId={}, cityId={}, name={})",
                event.eventId(), event.cityId(), event.name());
        weatherCacheService.cacheWeatherForFavorite(event);
    }
}
