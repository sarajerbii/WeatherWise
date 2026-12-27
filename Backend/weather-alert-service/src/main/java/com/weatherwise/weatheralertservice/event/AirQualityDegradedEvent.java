package com.weatherwise.weatheralertservice.event;

/**
 * Evenement consomme depuis air-quality-service quand la qualite de l'air est degradee (AQI > 100).
 * Exchange : weatherwise.events | Routing key : airquality.degraded
 * Format aligne sur com.weatherwise.airquality.event.AirQualityEvent.
 */
public record AirQualityDegradedEvent(
        String eventId,
        Long cityId,
        String cityName,
        Integer aqiValue,
        String category,
        String dominantPollutant,
        String observedAt
) {}
