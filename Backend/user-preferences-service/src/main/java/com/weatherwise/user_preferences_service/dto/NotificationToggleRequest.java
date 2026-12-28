package com.weatherwise.user_preferences_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /api/preferences/me/notifications. */
public record NotificationToggleRequest(
        @Schema(example = "false") @NotNull(message = "notificationsEnabled est obligatoire") Boolean notificationsEnabled
) {
}
