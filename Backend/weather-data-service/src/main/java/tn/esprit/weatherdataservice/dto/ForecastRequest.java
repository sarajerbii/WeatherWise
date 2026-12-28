package tn.esprit.weatherdataservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
public record ForecastRequest(
        @Schema(example = "1") @NotNull Long cityId,
        @NotNull @Valid ForecastPeriodDto period,
        @Schema(example = "11") @NotNull Double temperatureMin,
        @Schema(example = "19") @NotNull Double temperatureMax,
        @Schema(example = "30") @DecimalMin("0") @DecimalMax("100") Double precipitationProbability,
        @Schema(example = "1.5") @PositiveOrZero Double precipitationAmount,
        @Schema(example = "22") @PositiveOrZero Double windSpeed,
        @Schema(example = "Nuageux") @Size(max = 100) String condition) {}