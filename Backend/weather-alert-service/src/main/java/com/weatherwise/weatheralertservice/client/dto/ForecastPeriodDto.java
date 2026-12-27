package com.weatherwise.weatheralertservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastPeriodDto(
        Instant startTime,
        Instant endTime,
        String granularity
) {}
