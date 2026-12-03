package tn.esprit.cityfavoritesservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie l'événement {@link FavoriteAddedEvent} vers RabbitMQ après validation en base (AFTER_COMMIT).
 * Un échec de publication est journalisé sans bloquer ni annuler la réponse 201 du contrôleur.
 */
@Component
public class FavoriteEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(FavoriteEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String favoriteAddedRoutingKey;

    public FavoriteEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchange,
            @Value("${weatherwise.rabbitmq.routing-key.favorite-added:favorite.added}") String favoriteAddedRoutingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.favoriteAddedRoutingKey = favoriteAddedRoutingKey;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFavoriteAdded(FavoriteAddedEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchange, favoriteAddedRoutingKey, event);
            log.info("Événement FavoriteAdded publié (eventId={}, cityId={}, name={})",
                    event.eventId(), event.cityId(), event.name());
        } catch (Exception ex) {
            log.error("Impossible de publier FavoriteAdded vers RabbitMQ (eventId={}, cityId={}): {}",
                    event.eventId(), event.cityId(), ex.getMessage(), ex);
        }
    }
}
