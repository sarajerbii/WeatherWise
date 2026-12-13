package tn.esprit.weatherdataservice.dto;

/**
 * Message publié après l'enregistrement d'une observation ; consommé par Weather-Alert-Service.
 * Horodatages en ISO-8601 UTC (ex. "2026-12-04T14:20:00Z"). Unités : °C, km/h, %, mm.
 */
public record WeatherUpdatedDTO(
        String eventId,
        String eventType,
        Long cityId,
        String observationId,
        String observedAt,
        Double temperature,
        Double humidity,
        Double pressure,
        Double windSpeed,
        Double windDirection,
        String description,
        Double precipitationProbability,
        Double precipitationAmount,
        String occurredAt
) {}