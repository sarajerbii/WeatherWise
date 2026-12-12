package com.weatherwise.airquality.event;

/**
 * Événement PUBLIÉ par l'Air-Quality-Service quand l'air est dégradé (AQI > 100).
 * Routing key : airquality.degraded  (exchange : weatherwise.events)
 * Le Weather-Alert-Service pourra le consommer pour déclencher une alerte.
 * cityName peut être null (mesure saisie à la main) : ses règles d'alerte sont rattachées au NOM de la ville.
 */
public record AirQualityEvent(
        String eventId,
        Long cityId,
        String cityName,
        Integer aqiValue,
        String category,
        String dominantPollutant,
        String observedAt
) {}
