package com.weatherwise.user_preferences_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.weatherwise.user_preferences_service.enums.Language;
import com.weatherwise.user_preferences_service.enums.TemperatureUnit;
import com.weatherwise.user_preferences_service.enums.WindSpeedUnit;
import jakarta.validation.constraints.NotNull;

public record UserPreferenceRequest(
        @Schema(example = "CELSIUS") @NotNull(message = "temperatureUnit est obligatoire") TemperatureUnit temperatureUnit,
        @Schema(example = "KM_H") @NotNull(message = "windSpeedUnit est obligatoire") WindSpeedUnit windSpeedUnit,
        @Schema(example = "FR") @NotNull(message = "language est obligatoire") Language language,
        @Schema(example = "true") @NotNull(message = "notificationsEnabled est obligatoire") Boolean notificationsEnabled
) {
}
