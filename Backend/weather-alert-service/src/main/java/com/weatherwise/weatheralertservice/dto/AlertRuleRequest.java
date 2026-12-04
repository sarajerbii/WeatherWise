package com.weatherwise.weatheralertservice.dto;

import com.weatherwise.weatheralertservice.enums.ComparisonOperator;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AlertRuleRequest(
        @NotBlank(message = "name is required") String name,
        @NotNull(message = "parameter is required") WeatherParameter parameter,
        @NotNull(message = "operator is required") ComparisonOperator operator,
        @NotNull(message = "threshold is required") Double threshold,
        @NotNull(message = "severity is required") Severity severity,
        @NotBlank(message = "cityName is required") String cityName,
        Long cityId,
        @Email(message = "notificationEmail must be a valid e-mail") String notificationEmail,
        Boolean active
) {}
