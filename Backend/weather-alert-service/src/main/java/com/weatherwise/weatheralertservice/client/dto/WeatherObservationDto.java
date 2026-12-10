package com.weatherwise.weatheralertservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/**
 * Reponse JSON de weather-data-service (GET /api/weather/observations).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherObservationDto(
        String id,
        Long cityId,
        Instant observedAt,
        Double temperature,
        Double humidity,
        Double pressure,
        Double windSpeed,
        Double windDirection,
        String description
) {}
