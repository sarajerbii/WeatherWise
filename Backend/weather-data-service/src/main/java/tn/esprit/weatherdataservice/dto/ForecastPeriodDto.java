package tn.esprit.weatherdataservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import tn.esprit.weatherdataservice.model.Granularity;
public record ForecastPeriodDto(@Schema(example = "2026-12-29T00:00:00Z") @NotNull Instant startTime, @Schema(example = "2026-12-30T00:00:00Z") @NotNull Instant endTime,
                                @Schema(example = "DAILY") @NotNull Granularity granularity) {}
