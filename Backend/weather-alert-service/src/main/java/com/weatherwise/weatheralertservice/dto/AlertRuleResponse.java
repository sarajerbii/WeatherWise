package com.weatherwise.weatheralertservice.dto;

import com.weatherwise.weatheralertservice.enums.ComparisonOperator;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.model.AlertRule;

import java.time.LocalDateTime;

public record AlertRuleResponse(
        Long id,
        String name,
        WeatherParameter parameter,
        ComparisonOperator operator,
        Double threshold,
        Severity severity,
        Boolean active,
        String cityName,
        Long cityId,
        String notificationEmail,
        LocalDateTime createdAt
) {
    public static AlertRuleResponse from(AlertRule r) {
        return new AlertRuleResponse(r.getId(), r.getName(), r.getParameter(), r.getOperator(),
                r.getThreshold(), r.getSeverity(), r.getActive(), r.getCityName(), r.getCityId(),
                r.getNotificationEmail(), r.getCreatedAt());
    }
}
