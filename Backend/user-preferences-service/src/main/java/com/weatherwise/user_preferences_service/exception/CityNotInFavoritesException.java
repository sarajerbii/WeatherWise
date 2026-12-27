package com.weatherwise.user_preferences_service.exception;

public class CityNotInFavoritesException extends RuntimeException {

    public CityNotInFavoritesException(Long cityId) {
        super("La ville " + cityId + " n'appartient pas à vos villes favorites");
    }
}
