package tn.esprit.cityfavoritesservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FavoriteRequest(
        @Schema(example = "1") @NotNull Long cityId,
        @Schema(example = "Maison") @Size(max = 100) String alias) {
}
