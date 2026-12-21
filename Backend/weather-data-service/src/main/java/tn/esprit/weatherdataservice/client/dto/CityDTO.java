package tn.esprit.weatherdataservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Ville du référentiel City & Favorites-Service (GET /api/cities/{id}). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CityDTO(
        Long id,
        String name,
        String country,
        Double latitude,
        Double longitude,
        String timezone
) {}
