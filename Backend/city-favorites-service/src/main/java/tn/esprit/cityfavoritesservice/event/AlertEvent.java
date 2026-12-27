package tn.esprit.cityfavoritesservice.event;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * Copie locale du contrat publie par Weather-Alert-Service sur l'exchange {@code weatherwise.events}
 * (AlertTriggeredMessage) : le type est porte par le champ JSON {@code eventType}.
 */
public record AlertEvent(
        @JsonProperty("eventType") Type type,
        Long alertId,
        Long cityId,
        String severity,
        String message,
        LocalDateTime expiresAt
) {
    public enum Type {
        @JsonProperty("AlertTriggered") TRIGGERED,
        @JsonProperty("AlertResolved") RESOLVED
    }
}
