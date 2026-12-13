package com.weatherwise.weatheralertservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AirQualityIndexDto(
        Integer aqiValue,
        String category,
        String dominantPollutant
) {}
