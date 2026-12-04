package com.weatherwise.weatheralertservice.event;

import java.time.LocalDateTime;

/**
 * Evenement metier publie sur RabbitMQ (exchange {@code weatherwise.events}) quand une alerte
 * est declenchee ({@link Type#TRIGGERED}) ou resolue/expiree ({@link Type#RESOLVED}).
 * {@code cityId} reference la ville cote City-Favorites-Service : aucun lien en base entre services.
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
