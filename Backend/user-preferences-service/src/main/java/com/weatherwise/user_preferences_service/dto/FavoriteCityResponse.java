package com.weatherwise.user_preferences_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@JsonIgnoreProperties(ignoreUnknown = true)
public record FavoriteCityResponse(
        Long id,
        String alias,
        CityResponse city
) {

    public boolean refersTo(Long wantedCityId) {
        return wantedCityId != null && city != null && wantedCityId.equals(city.id());
    }
}
