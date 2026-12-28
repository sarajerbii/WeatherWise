package com.weatherwise.trip.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.weatherwise.trip.entity.TripStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TripRequest(
        @Schema(example = "Week-end à Sousse") @NotBlank @Size(max = 100) String title,
        @Schema(example = "Deux jours en famille") @Size(max = 500) String description,
        @Schema(example = "2027-01-02") @NotNull LocalDate startDate,
        @Schema(example = "2027-01-04") @NotNull LocalDate endDate,
        TripStatus status
) {}
