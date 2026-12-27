package com.weatherwise.trip.dto;

import com.weatherwise.trip.entity.RiskLevel;

import java.util.List;

public record StopSummary(StopResponse stop, List<ForecastDto> forecasts,
                          List<RecommendationItem> recommendations,
                          RiskLevel riskLevel, String weatherSummary,
                          Remote.AirQuality airQuality) {}
