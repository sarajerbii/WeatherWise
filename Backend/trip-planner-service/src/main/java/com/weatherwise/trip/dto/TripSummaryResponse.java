package com.weatherwise.trip.dto;

import com.weatherwise.trip.entity.RiskLevel;

import java.util.List;

public record TripSummaryResponse(TripResponse trip, RiskLevel overallRiskLevel,
                                  List<StopSummary> stopsSummary) {}
