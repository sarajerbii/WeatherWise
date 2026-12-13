package com.weatherwise.weatheralertservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Reponse JSON de weather-data-service (GET /api/weather/forecasts).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastDto(
        String id,
        Long cityId,
        ForecastPeriodDto period,
        Double temperatureMin,
        Double temperatureMax,
        Double precipitationProbability,
        Double precipitationAmount,
        Double windSpeed,
        String condition
) {}
