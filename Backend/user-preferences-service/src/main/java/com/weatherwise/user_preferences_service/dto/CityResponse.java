package com.weatherwise.user_preferences_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@JsonIgnoreProperties(ignoreUnknown = true)
public record CityResponse(
        Long id,
        String name,
        String country
) {
}
