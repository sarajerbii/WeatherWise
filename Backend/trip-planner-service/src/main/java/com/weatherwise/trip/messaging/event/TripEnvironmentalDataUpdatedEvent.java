package com.weatherwise.trip.messaging.event;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/** Événement publié par Trip-Planner vers Weather-Insights (routing key trip.environment.updated). */
public record TripEnvironmentalDataUpdatedEvent(
        String eventType,
        Long tripId,
        String city,
        Integer aqi,
        String category,
        String riskLevel,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime timestamp) {
}
