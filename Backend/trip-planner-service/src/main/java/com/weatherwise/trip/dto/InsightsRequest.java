package com.weatherwise.trip.dto;

/** Corps de POST /api/insights/analyze. */
public record InsightsRequest(Long cityId, String city, Double temperature, Double humidity,
                              Double windSpeed, Double precipitationProbability) {}
