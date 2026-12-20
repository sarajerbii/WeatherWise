package com.weatherwise.user_preferences_service.dto;

import com.weatherwise.user_preferences_service.entity.UserPreference;
import com.weatherwise.user_preferences_service.enums.Language;
import com.weatherwise.user_preferences_service.enums.NotificationChannel;
import com.weatherwise.user_preferences_service.enums.TemperatureUnit;
import com.weatherwise.user_preferences_service.enums.WindSpeedUnit;

public record PreferencesUpdatedEvent(
        String userId,
        TemperatureUnit temperatureUnit,
        WindSpeedUnit windSpeedUnit,
        Language language,
        NotificationChannel notificationChannel,
        boolean notificationsEnabled
) {

    public static PreferencesUpdatedEvent from(UserPreference p) {
        return new PreferencesUpdatedEvent(
                p.getUserId(),
                p.getTemperatureUnit(),
                p.getWindSpeedUnit(),
                p.getLanguage(),
                p.getNotificationChannel(),
                p.isNotificationsEnabled()
        );
    }
}
