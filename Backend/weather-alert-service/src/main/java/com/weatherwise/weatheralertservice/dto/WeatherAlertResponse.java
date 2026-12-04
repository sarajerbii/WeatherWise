package com.weatherwise.weatheralertservice.dto;

import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.model.WeatherAlert;

import java.time.LocalDateTime;

public record WeatherAlertResponse(
        Long id,
        Long ruleId,
        String ruleName,
        String cityName,
        Long cityId,
        WeatherParameter parameter,
        Double measuredValue,
        Severity severity,
        AlertStatus status,
        String message,
        LocalDateTime triggeredAt,
        LocalDateTime expiresAt
) {
    public static WeatherAlertResponse from(WeatherAlert a) {
        return new WeatherAlertResponse(a.getId(), a.getRule().getId(), a.getRule().getName(),
                a.getRule().getCityName(), a.getRule().getCityId(), a.getRule().getParameter(), a.getMeasuredValue(),
                a.getSeverity(), a.getStatus(), a.getMessage(), a.getTriggeredAt(), a.getExpiresAt());
    }
}
