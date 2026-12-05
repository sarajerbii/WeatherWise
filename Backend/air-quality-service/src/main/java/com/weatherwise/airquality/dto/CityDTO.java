package com.weatherwise.airquality.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Les champs de la ville renvoyés par le City & Favorites-Service
// (les autres champs du JSON sont ignorés)
@JsonIgnoreProperties(ignoreUnknown = true)
public record CityDTO(
        Long id,
        String name,
        String country,
        Double latitude,
        Double longitude
) {}
