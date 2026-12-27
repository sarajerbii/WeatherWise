package com.weatherwise.user_preferences_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@JsonIgnoreProperties(ignoreUnknown = true)
public record FavoriteCityResponse(
        Long id,
        String alias,
        CityResponse city
) {

    /** Vrai si ce favori désigne la ville donnée (identifiant de la ville = city.id). */
    public boolean refersTo(Long wantedCityId) {
        return wantedCityId != null && city != null && wantedCityId.equals(city.id());
    }
}
