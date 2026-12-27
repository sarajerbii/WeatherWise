package com.weatherwise.user_preferences_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@JsonIgnoreProperties(ignoreUnknown = true)
public record FavoriteAddedEvent(
        String userId,
        Long cityId
) {
}
