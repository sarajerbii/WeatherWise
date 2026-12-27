package com.weatherwise.weatheralertservice.dto;

import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EvaluateRequest(
        @NotBlank(message = "cityName is required") String cityName,
        @NotNull(message = "parameter is required") WeatherParameter parameter,
        @NotNull(message = "value is required") Double value
) {}
