package com.weatherwise.user_preferences_service.dto;

import jakarta.validation.constraints.NotNull;


public record DefaultCityRequest(
        @NotNull(message = "defaultCityId est obligatoire") Long defaultCityId
) {
}
