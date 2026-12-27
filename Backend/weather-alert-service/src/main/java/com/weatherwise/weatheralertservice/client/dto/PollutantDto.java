package com.weatherwise.weatheralertservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PollutantDto(
        String type,
        Double value,
        String unit
) {}
