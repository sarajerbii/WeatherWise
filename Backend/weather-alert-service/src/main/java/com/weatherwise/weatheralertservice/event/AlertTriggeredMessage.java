package com.weatherwise.weatheralertservice.event;

import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;

/**
 * Evenement publie par weather-alert-service lorsqu'une nouvelle alerte est declenchee.
 * Exchange : weatherwise.events | Routing key : alert.triggered
 * Peut etre consomme en asynchrone par trip-planner-service ou tout autre microservice abonne.
 */
public record AlertTriggeredMessage(
        String eventId,
        String eventType,
        Long alertId,
        Long ruleId,
        String ruleName,
        Long cityId,
        String cityName,
        WeatherParameter parameter,
        Severity severity,
        Double measuredValue,
        Double threshold,
        String message,
        String triggeredAt,
        String expiresAt
) {}
