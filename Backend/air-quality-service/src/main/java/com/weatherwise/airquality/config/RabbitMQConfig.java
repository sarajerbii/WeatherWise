package com.weatherwise.airquality.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Même convention que les autres services WeatherWise :
 * - un exchange partagé "weatherwise.events" (topic)
 * - chaque consommateur a SA propre queue liée à une routing key
 * - une dead-letter queue (DLQ) pour les messages en échec
 * - messages en JSON
 */
@Configuration
public class RabbitMQConfig {

    // ---------- Exchanges (mêmes paramètres que les autres services !) ----------

    @Bean
    public TopicExchange weatherwiseEventsExchange(
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchangeName) {
        return ExchangeBuilder.topicExchange(exchangeName).durable(true).build();
    }

    @Bean
    public DirectExchange weatherwiseDeadLetterExchange(
            @Value("${weatherwise.rabbitmq.dlx:weatherwise.dlx}") String dlxName) {
        return ExchangeBuilder.directExchange(dlxName).durable(true).build();
    }

    // ---------- JE CONSOMME : favorite.added (publié par City & Favorites) ----------

    @Bean
    public Queue favoriteAddedDeadLetterQueue(
            @Value("${weatherwise.rabbitmq.dlq.favorite-added:air-quality.favorite.added.dlq}") String dlqName) {
        return QueueBuilder.durable(dlqName).build();
    }

    @Bean
    public Binding favoriteAddedDlqBinding(
            Queue favoriteAddedDeadLetterQueue,
            DirectExchange weatherwiseDeadLetterExchange,
            @Value("${weatherwise.rabbitmq.dlq.favorite-added:air-quality.favorite.added.dlq}") String dlqName) {
        return BindingBuilder.bind(favoriteAddedDeadLetterQueue)
                .to(weatherwiseDeadLetterExchange).with(dlqName);
    }

    @Bean
    public Queue favoriteAddedQueue(
            @Value("${weatherwise.rabbitmq.queue.favorite-added:air-quality.favorite.added.queue}") String queueName,
            @Value("${weatherwise.rabbitmq.dlx:weatherwise.dlx}") String dlxName,
            @Value("${weatherwise.rabbitmq.dlq.favorite-added:air-quality.favorite.added.dlq}") String dlqName) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(dlxName)
                .deadLetterRoutingKey(dlqName)
                .build();
    }

    @Bean
    public Binding favoriteAddedBinding(
            Queue favoriteAddedQueue,
            TopicExchange weatherwiseEventsExchange,
            @Value("${weatherwise.rabbitmq.routing-key.favorite-added:favorite.added}") String routingKey) {
        return BindingBuilder.bind(favoriteAddedQueue).to(weatherwiseEventsExchange).with(routingKey);
    }

    // ---------- JE PRODUIS : airquality.degraded ----------
    // QUEUE DE TEST : sans elle, un message publié sans queue liée est perdu.
    // À supprimer quand le Weather-Alert-Service aura sa propre queue sur "airquality.degraded".

    @Bean
    public Queue airQualityDegradedTestQueue() {
        return QueueBuilder.durable("air-quality.degraded.test.queue").build();
    }

    @Bean
    public Binding airQualityDegradedTestBinding(
            Queue airQualityDegradedTestQueue,
            TopicExchange weatherwiseEventsExchange,
            @Value("${weatherwise.rabbitmq.routing-key.air-quality-degraded:airquality.degraded}") String routingKey) {
        return BindingBuilder.bind(airQualityDegradedTestQueue)
                .to(weatherwiseEventsExchange).with(routingKey);
    }

    // ---------- JE PRODUIS : air.quality.updated ----------
    // Même exchange (direct, durable) que le Trip-Planner-Service, qui déclare la queue et le binding.

    @Bean
    public DirectExchange environmentExchange(
            @Value("${weatherwise.rabbitmq.environment-exchange:weatherwise.environment.exchange}") String exchangeName) {
        return ExchangeBuilder.directExchange(exchangeName).durable(true).build();
    }

    // ---------- Conversion JSON (identique à celle de Sara) ----------

    @Bean
    public MessageConverter messageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        converter.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
