package com.weatherwise.weatheralertservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EvaluateRequest(
        @Schema(example = "Tunis") @NotBlank(message = "cityName is required") String cityName,
        @Schema(example = "TEMPERATURE") @NotNull(message = "parameter is required") WeatherParameter parameter,
        @Schema(example = "39") @NotNull(message = "value is required") Double value
) {}
