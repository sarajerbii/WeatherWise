package tn.esprit.cityfavoritesservice.event;

/**
 * Événement métier publié sur RabbitMQ lorsqu'un utilisateur ajoute une ville à ses favoris.
 */
public record FavoriteAddedEvent(
        String eventId,
        String userId,
        Long cityId,
        String name,
        Double latitude,
        Double longitude
) {}
