package tn.esprit.cityfavoritesservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FavoriteRequest(
        @NotNull Long cityId,
        @Size(max = 100) String alias) {
}
