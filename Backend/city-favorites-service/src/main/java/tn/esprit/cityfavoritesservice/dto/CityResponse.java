package tn.esprit.cityfavoritesservice.dto;

import tn.esprit.cityfavoritesservice.entity.City;

public record CityResponse(Long id, String name, String country, Double latitude, Double longitude, String timezone) {

    public static CityResponse from(City c) {
        return new CityResponse(c.getId(), c.getName(), c.getCountry(), c.getLatitude(), c.getLongitude(), c.getTimezone());
    }
}
