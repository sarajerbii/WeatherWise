package com.weatherwise.weatheralertservice.event;

/**
 * Evenement consomme depuis weather-data-service.
 * Exchange : weatherwise.events | Routing key : weather.updated
 * Format aligne sur tn.esprit.weatherdataservice.dto.WeatherUpdatedDTO.
 */
public record WeatherUpdatedEvent(
        String eventId,
        String eventType,
        Long cityId,
        String observationId,
        String observedAt,
        Double temperature,
        Double humidity,
        Double pressure,
        Double windSpeed,
        Double windDirection,
        String description,
        Double precipitationProbability,
        Double precipitationAmount,
        String occurredAt
) {}
