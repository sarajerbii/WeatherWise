package com.weatherwise.weatheralertservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Page JSON retournee par weather-data-service (PagedModel<WeatherObservationResponse>).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherObservationPageDto(
        List<WeatherObservationDto> content
) {}
