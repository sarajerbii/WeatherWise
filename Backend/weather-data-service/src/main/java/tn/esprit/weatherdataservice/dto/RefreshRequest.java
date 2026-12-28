package tn.esprit.weatherdataservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Demande d'actualisation d'une ville : ses coordonnées sont lues auprès de City-Favorites-Service. */
public record RefreshRequest(@Schema(example = "1") @NotNull Long cityId) {}
