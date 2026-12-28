package tn.esprit.weatherdataservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
public record WeatherObservationRequest(
        @Schema(example = "1") @NotNull Long cityId,
        @Schema(example = "2026-12-28T10:00:00Z") @NotNull @PastOrPresent Instant observedAt,
        @Schema(example = "18.5") @NotNull @DecimalMin("-90") @DecimalMax("60") Double temperature,
        @Schema(example = "62") @NotNull @DecimalMin("0") @DecimalMax("100") Double humidity,
        @Schema(example = "1015") @NotNull @Positive Double pressure,
        @Schema(example = "14") @NotNull @PositiveOrZero Double windSpeed,
        @Schema(example = "270") @DecimalMin("0") @DecimalMax("360") Double windDirection,
        @Schema(example = "Ciel dégagé") @Size(max = 200) String description) {}