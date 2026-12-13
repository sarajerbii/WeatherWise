package com.weatherwise.weatheralertservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reponse JSON de air-quality-service (GET /api/air-quality/city/{cityId}/current).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AirQualityObservationDto(
        String id,
        Long cityId,
        String cityName,
        LocalDateTime observedAt,
        String source,
        Double pollenLevel,
        List<PollutantDto> pollutants,
        AirQualityIndexDto airQualityIndex
) {}
