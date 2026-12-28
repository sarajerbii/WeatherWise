package com.weatherwise.trip.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record StopRequest(
        @Schema(example = "3") Long cityId,
        @Schema(example = "Sousse") @NotBlank @Size(max = 100) String cityName,
        @Schema(example = "Tunisie") @Size(max = 100) String country,
        @Schema(example = "2027-01-02") @NotNull LocalDate arrivalDate,
        @Schema(example = "2027-01-04") @NotNull LocalDate departureDate
) {}
