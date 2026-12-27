package com.weatherwise.airquality.scheduler;

import com.weatherwise.airquality.entity.AirQualityObservation;
import com.weatherwise.airquality.service.AirQualityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Met à jour régulièrement la qualité de l'air des villes déjà connues.
 * Le Weather-Alert-Service interroge GET /city/{id}/current toutes les minutes :
 * sans cette tâche, la mesure resterait celle du dernier appel manuel.
 */
@Component
public class AirQualityScheduler {

    private static final Logger log = LoggerFactory.getLogger(AirQualityScheduler.class);

    private final MongoTemplate mongoTemplate;
    private final AirQualityService service;

    @Value("${app.scheduler.air-quality.enabled:true}")
    private boolean enabled;

    public AirQualityScheduler(MongoTemplate mongoTemplate, AirQualityService service) {
        this.mongoTemplate = mongoTemplate;
        this.service = service;
    }

    // par défaut : toutes les 30 minutes (1 800 000 ms), premier passage après 1 minute
    @Scheduled(
            fixedDelayString = "${app.scheduler.air-quality.fixed-delay-ms:1800000}",
            initialDelayString = "${app.scheduler.air-quality.initial-delay-ms:60000}")
    public void refreshKnownCities() {
        if (!enabled) {
            return;
        }

        // Villes pour lesquelles j'ai déjà au moins une mesure
        List<Long> cityIds = mongoTemplate.findDistinct(
                new Query(), "cityId", AirQualityObservation.class, Long.class);

        log.info("[Scheduler] Mise à jour de {} ville(s)", cityIds.size());

        for (Long cityId : cityIds) {
            try {
                // appel synchrone au City-Service (coordonnées), puis Open-Meteo
                service.refreshForCity(cityId);
            } catch (Exception e) {
                // une ville en échec ne doit pas bloquer les autres
                log.warn("[Scheduler] Ville {} non mise à jour : {}", cityId, e.getMessage());
            }
        }
    }
}