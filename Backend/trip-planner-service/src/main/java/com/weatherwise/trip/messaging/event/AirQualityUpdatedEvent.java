package com.weatherwise.trip.messaging.event;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Événement publié par Air-Quality-Service (routing key air.quality.updated). */
public record AirQualityUpdatedEvent(
        @NotNull @Pattern(regexp = "AirQualityUpdated") String eventType,
        @NotBlank @Size(max = 100) String city,
        @NotNull @Min(0) @Max(500) Integer aqi,
        @NotBlank @Size(max = 100) String category,
        @NotBlank @Size(max = 30) String riskLevel,
        @NotNull LocalDateTime timestamp) {
}
