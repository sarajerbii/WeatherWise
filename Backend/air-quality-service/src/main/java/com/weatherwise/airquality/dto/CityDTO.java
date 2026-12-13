package com.weatherwise.airquality.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Correspond à la réponse GET /api/cities/{id} du City & Favorites-Service
// (id, name, country, latitude, longitude, timezone) - les champs inutiles sont ignorés
@JsonIgnoreProperties(ignoreUnknown = true)
public record CityDTO(
        Long id,
        String name,
        String country,
        Double latitude,
        Double longitude
) {}
