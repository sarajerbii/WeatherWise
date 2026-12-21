package com.weatherwise.user_preferences_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String PREFERENCES_UPDATED_QUEUE = "preferences.updated";

    public static final String WEATHERWISE_EXCHANGE = "weatherwise.events";
    public static final String FAVORITE_ADDED_ROUTING_KEY = "favorite.added";
    // Queue propre à ce service, liée à l'exchange
    public static final String FAVORITE_ADDED_QUEUE = "user-preferences.favorite-added.queue";

    @Bean
    public Queue preferencesUpdatedQueue() {
        return new Queue(PREFERENCES_UPDATED_QUEUE, true);
    }

    @Bean
    public TopicExchange weatherwiseEventsExchange() {
        return new TopicExchange(WEATHERWISE_EXCHANGE, true, false);
    }

    @Bean
    public Queue favoriteAddedQueue() {
        return new Queue(FAVORITE_ADDED_QUEUE, true);
    }

    @Bean
    public Binding favoriteAddedBinding() {
        return BindingBuilder.bind(favoriteAddedQueue())
                .to(weatherwiseEventsExchange())
                .with(FAVORITE_ADDED_ROUTING_KEY);
    }
}
