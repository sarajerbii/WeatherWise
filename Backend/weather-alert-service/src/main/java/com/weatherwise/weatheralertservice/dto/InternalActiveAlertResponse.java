package com.weatherwise.weatheralertservice.dto;

import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Alerte active retournee a Trip-Planner-Service")
public record InternalActiveAlertResponse(
        @Schema(description = "Parametre meteo ou qualite de l'air", example = "TEMPERATURE")
        WeatherParameter parameter,
        @Schema(description = "Niveau de gravite de l'alerte", example = "WARNING")
        Severity severity,
        @Schema(description = "Valeur mesuree ayant declenche l'alerte", example = "38.5")
        Double measuredValue,
        @Schema(description = "Seuil configure dans la regle", example = "35.0")
        Double threshold,
        @Schema(description = "Date d'expiration de l'alerte")
        LocalDateTime expiresAt
) {
    public static InternalActiveAlertResponse from(WeatherAlert a) {
        return new InternalActiveAlertResponse(
                a.getRule().getParameter(),
                a.getSeverity(),
                a.getMeasuredValue(),
                a.getRule().getThreshold(),
                a.getExpiresAt()
        );
    }
}
