package com.weatherwise.airquality.event;

/**
 * Événement REÇU depuis RabbitMQ quand un utilisateur ajoute une ville à ses favoris.
 * Copie du contrat publié par le City & Favorites-Service (Aziz).
 */
public record FavoriteAddedEvent(
        String eventId,
        String userId,
        Long cityId,
        String name,
        Double latitude,
        Double longitude
) {}
