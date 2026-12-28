package com.weatherwise.weatheralertservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.weatherwise.weatheralertservice.enums.AlertStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(
        @Schema(example = "RESOLVED") @NotNull(message = "status is required") AlertStatus status
) {}
