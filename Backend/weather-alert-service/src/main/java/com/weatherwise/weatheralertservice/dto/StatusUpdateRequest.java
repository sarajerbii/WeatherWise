package com.weatherwise.weatheralertservice.dto;

import com.weatherwise.weatheralertservice.enums.AlertStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(
        @NotNull(message = "status is required") AlertStatus status
) {}
