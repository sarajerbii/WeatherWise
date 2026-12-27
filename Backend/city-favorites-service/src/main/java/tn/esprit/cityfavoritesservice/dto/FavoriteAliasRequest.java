package tn.esprit.cityfavoritesservice.dto;

import jakarta.validation.constraints.Size;

public record FavoriteAliasRequest(@Size(max = 100) String alias) {
}
