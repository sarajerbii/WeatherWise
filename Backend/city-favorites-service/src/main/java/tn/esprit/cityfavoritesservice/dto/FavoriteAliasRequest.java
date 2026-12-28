package tn.esprit.cityfavoritesservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record FavoriteAliasRequest(@Schema(example = "Bureau") @Size(max = 100) String alias) {
}
