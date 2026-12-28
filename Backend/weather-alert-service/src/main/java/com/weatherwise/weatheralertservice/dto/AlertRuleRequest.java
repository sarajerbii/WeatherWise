package com.weatherwise.weatheralertservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.weatherwise.weatheralertservice.enums.ComparisonOperator;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AlertRuleRequest(
        @Schema(example = "Forte chaleur") @NotBlank(message = "name is required") String name,
        @Schema(example = "TEMPERATURE") @NotNull(message = "parameter is required") WeatherParameter parameter,
        @Schema(example = "GREATER_THAN") @NotNull(message = "operator is required") ComparisonOperator operator,
        @Schema(example = "35") @NotNull(message = "threshold is required") Double threshold,
        @Schema(example = "WARNING") @NotNull(message = "severity is required") Severity severity,
        @Schema(example = "Tunis") @NotBlank(message = "cityName is required") String cityName,
        @Schema(example = "1") Long cityId,
        @Schema(example = "demo-user@weatherwise.local") @Email(message = "notificationEmail must be a valid e-mail") String notificationEmail,
        @Schema(example = "true") Boolean active
) {}
