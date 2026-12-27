package tn.esprit.cityfavoritesservice.dto;

import tn.esprit.cityfavoritesservice.entity.CityAlertStatus;
import tn.esprit.cityfavoritesservice.entity.FavoriteCity;

import java.time.LocalDateTime;

public record FavoriteResponse(Long id, String alias, LocalDateTime addedAt, CityResponse city, ActiveAlert activeAlert) {

    /** Alerte meteo active pour la ville du favori, recopie de city_alert_status (null si aucune). */
    public record ActiveAlert(Long alertId, String severity, String message, LocalDateTime expiresAt) {
    }

    public static FavoriteResponse from(FavoriteCity f) {
        return from(f, null);
    }

    public static FavoriteResponse from(FavoriteCity f, CityAlertStatus alert) {
        ActiveAlert activeAlert = (alert == null) ? null
                : new ActiveAlert(alert.getAlertId(), alert.getSeverity(), alert.getMessage(), alert.getExpiresAt());
        return new FavoriteResponse(f.getId(), f.getAlias(), f.getAddedAt(), CityResponse.from(f.getCity()), activeAlert);
    }
}
