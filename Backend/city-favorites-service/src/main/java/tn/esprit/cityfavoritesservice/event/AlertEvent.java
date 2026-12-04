package tn.esprit.cityfavoritesservice.event;

import java.time.LocalDateTime;

/**
 * Copie locale du contrat publie par Weather-Alert-Service sur l'exchange {@code weatherwise.events}.
 * {@code type} vaut TRIGGERED (alerte declenchee) ou RESOLVED (alerte resolue ou expiree).
 */
public record AlertEvent(
        Type type,
        Long alertId,
        Long cityId,
        String severity,
        String message,
        LocalDateTime expiresAt
) {
    public enum Type { TRIGGERED, RESOLVED }
}
