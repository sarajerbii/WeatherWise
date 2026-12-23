package com.weatherwise.user_preferences_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // ---- Queue publiée par ce service (consommée par Weather-Alert-Service)
    public static final String PREFERENCES_UPDATED_QUEUE = "preferences.updated";

    // ---- Evenement reçu de City & Favorites : il publie sur l'exchange "weatherwise.events"
    //      avec la routing key "favorite.added" (il n'écrit pas directement dans une queue)
    public static final String WEATHERWISE_EXCHANGE = "weatherwise.events";
    public static final String FAVORITE_ADDED_ROUTING_KEY = "favorite.added";
    // Queue propre à ce service, liée à l'exchange
    public static final String FAVORITE_ADDED_QUEUE = "user-preferences.favorite-added.queue";

    // Créer la queue preferences.updated dans RabbitMQ (durable, comme dans l'atelier)
    @Bean
    public Queue preferencesUpdatedQueue() {
        return new Queue(PREFERENCES_UPDATED_QUEUE, true);
    }

    // Même exchange que City & Favorites (topic, durable) : les paramètres doivent être identiques
    @Bean
    public TopicExchange weatherwiseEventsExchange() {
        return new TopicExchange(WEATHERWISE_EXCHANGE, true, false);
    }

    @Bean
    public Queue favoriteAddedQueue() {
        return new Queue(FAVORITE_ADDED_QUEUE, true);
    }

    // Relier la queue à l'exchange : elle reçoit tous les messages "favorite.added"
    @Bean
    public Binding favoriteAddedBinding() {
        return BindingBuilder.bind(favoriteAddedQueue())
                .to(weatherwiseEventsExchange())
                .with(FAVORITE_ADDED_ROUTING_KEY);
    }
}
