package com.weatherwise.weatheralertservice.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Evenement consomme depuis user-preferences-service (queue "preferences.updated").
 * Format aligne sur com.weatherwise.user_preferences_service.dto.PreferencesUpdatedEvent.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PreferencesUpdatedEvent(
        String userId,
        String temperatureUnit,
        String windSpeedUnit,
        String language,
        String notificationChannel,
        boolean notificationsEnabled
) {}
