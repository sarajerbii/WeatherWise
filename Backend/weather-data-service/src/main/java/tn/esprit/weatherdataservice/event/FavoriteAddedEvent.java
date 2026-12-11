package tn.esprit.weatherdataservice.event;

/**
 * Événement reçu depuis RabbitMQ lorsqu'une ville est ajoutée aux favoris d'un utilisateur.
 */
public record FavoriteAddedEvent(
        String eventId,
        String userId,
        Long cityId,
        String name,
        Double latitude,
        Double longitude
) {}
