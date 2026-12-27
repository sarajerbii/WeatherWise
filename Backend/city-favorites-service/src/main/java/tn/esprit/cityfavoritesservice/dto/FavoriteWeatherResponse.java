package tn.esprit.cityfavoritesservice.dto;

/**
 * Un favori accompagné de sa dernière observation météo (null si Weather-Data-Service
 * n'a pas encore de donnée pour cette ville ou est indisponible).
 */
public record FavoriteWeatherResponse(
        FavoriteResponse favorite,
        WeatherObservationDTO weather
) {}
