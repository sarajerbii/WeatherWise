package tn.esprit.weatherdataservice.dto;

import jakarta.validation.constraints.NotNull;

/** Demande d'actualisation d'une ville : ses coordonnées sont lues auprès de City-Favorites-Service. */
public record RefreshRequest(@NotNull Long cityId) {}
