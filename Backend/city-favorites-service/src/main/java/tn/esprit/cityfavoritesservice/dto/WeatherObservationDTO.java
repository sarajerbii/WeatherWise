package tn.esprit.cityfavoritesservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

/** Dernière observation météo d'une ville, recopiée depuis Weather-Data-Service. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherObservationDTO(
        String id,
        Long cityId,
        Instant observedAt,
        Double temperature,
        Double humidity,
        Double pressure,
        Double windSpeed,
        Double windDirection,
        String description
) {}
