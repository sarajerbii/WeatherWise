package com.weatherwise.weatheralertservice.event;

import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;

/**
 * Evenement publie par weather-alert-service lorsqu'une alerte est declenchee ou cloturee.
 * Exchange : weatherwise.events
 * - routing key alert.triggered : eventType = "AlertTriggered"
 * - routing key alert.resolved  : eventType = "AlertResolved"
 * Consomme en asynchrone par city-favorites-service ou tout autre microservice abonne.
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
