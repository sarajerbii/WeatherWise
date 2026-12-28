package com.weatherwise.user_preferences_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;


public record DefaultCityRequest(
        @Schema(example = "1") @NotNull(message = "defaultCityId est obligatoire") Long defaultCityId
) {
}
