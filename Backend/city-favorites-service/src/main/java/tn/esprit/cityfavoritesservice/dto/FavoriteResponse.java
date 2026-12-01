package tn.esprit.cityfavoritesservice.dto;

import tn.esprit.cityfavoritesservice.entity.FavoriteCity;

import java.time.LocalDateTime;

public record FavoriteResponse(Long id, String alias, LocalDateTime addedAt, CityResponse city) {

    public static FavoriteResponse from(FavoriteCity f) {
        return new FavoriteResponse(f.getId(), f.getAlias(), f.getAddedAt(), CityResponse.from(f.getCity()));
    }
}
