package com.weatherwise.weatheralertservice.config;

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
 * Topologie RabbitMQ de Weather-Alert-Service, alignee sur la convention WeatherWise :
 * - Exchange partage "weatherwise.events" (topic, durable)
 * - Dead-letter exchange partage "weatherwise.dlx" (direct, durable)
 * - 2 queues consommees (avec DLQ dediee) : weather.updated et airquality.degraded
 * - Conversion JSON sans couplage de packages (TypePrecedence.INFERRED)
 */
@Configuration
public class RabbitMQConfig {

    // ---------- Exchanges partages WeatherWise ----------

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

    // ---------- CONSOMME : weather.updated (publie par weather-data-service) ----------

    @Bean
    public Queue weatherUpdatedDeadLetterQueue(
            @Value("${weatherwise.rabbitmq.dlq.weather-updated:weather-alert.weather.updated.dlq}") String dlqName) {
        return QueueBuilder.durable(dlqName).build();
    }

    @Bean
    public Binding weatherUpdatedDlqBinding(
            Queue weatherUpdatedDeadLetterQueue,
            DirectExchange weatherwiseDeadLetterExchange,
            @Value("${weatherwise.rabbitmq.dlq.weather-updated:weather-alert.weather.updated.dlq}") String dlqName) {
        return BindingBuilder.bind(weatherUpdatedDeadLetterQueue)
                .to(weatherwiseDeadLetterExchange)
                .with(dlqName);
    }

    @Bean
    public Queue weatherUpdatedQueue(
            @Value("${weatherwise.rabbitmq.queue.weather-updated:weather-alert.weather.updated.queue}") String queueName,
            @Value("${weatherwise.rabbitmq.dlx:weatherwise.dlx}") String dlxName,
            @Value("${weatherwise.rabbitmq.dlq.weather-updated:weather-alert.weather.updated.dlq}") String dlqName) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(dlxName)
                .deadLetterRoutingKey(dlqName)
                .build();
    }

    @Bean
    public Binding weatherUpdatedBinding(
            Queue weatherUpdatedQueue,
            TopicExchange weatherwiseEventsExchange,
            @Value("${weatherwise.rabbitmq.routing-key.weather-updated:weather.updated}") String routingKey) {
        return BindingBuilder.bind(weatherUpdatedQueue)
                .to(weatherwiseEventsExchange)
                .with(routingKey);
    }

    // ---------- CONSOMME : airquality.degraded (publie par air-quality-service) ----------

    @Bean
    public Queue airQualityDegradedDeadLetterQueue(
            @Value("${weatherwise.rabbitmq.dlq.air-quality-degraded:weather-alert.airquality.degraded.dlq}") String dlqName) {
        return QueueBuilder.durable(dlqName).build();
    }

    @Bean
    public Binding airQualityDegradedDlqBinding(
            Queue airQualityDegradedDeadLetterQueue,
            DirectExchange weatherwiseDeadLetterExchange,
            @Value("${weatherwise.rabbitmq.dlq.air-quality-degraded:weather-alert.airquality.degraded.dlq}") String dlqName) {
        return BindingBuilder.bind(airQualityDegradedDeadLetterQueue)
                .to(weatherwiseDeadLetterExchange)
                .with(dlqName);
    }

    @Bean
    public Queue airQualityDegradedQueue(
            @Value("${weatherwise.rabbitmq.queue.air-quality-degraded:weather-alert.airquality.degraded.queue}") String queueName,
            @Value("${weatherwise.rabbitmq.dlx:weatherwise.dlx}") String dlxName,
            @Value("${weatherwise.rabbitmq.dlq.air-quality-degraded:weather-alert.airquality.degraded.dlq}") String dlqName) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(dlxName)
                .deadLetterRoutingKey(dlqName)
                .build();
    }

    @Bean
    public Binding airQualityDegradedBinding(
            Queue airQualityDegradedQueue,
            TopicExchange weatherwiseEventsExchange,
            @Value("${weatherwise.rabbitmq.routing-key.air-quality-degraded:airquality.degraded}") String routingKey) {
        return BindingBuilder.bind(airQualityDegradedQueue)
                .to(weatherwiseEventsExchange)
                .with(routingKey);
    }

    // ---------- CONSOMME : preferences.updated (publie par user-preferences-service) ----------
    // Meme declaration durable sans arguments DLX que user-preferences-service (evite PRECONDITION_FAILED).

    @Bean
    public Queue preferencesUpdatedQueue(
            @Value("${weatherwise.rabbitmq.queue.preferences-updated:preferences.updated}") String queueName) {
        return QueueBuilder.durable(queueName).build();
    }

    // ---------- Conversion JSON (compatible weather-data-service et air-quality-service) ----------

    @Bean
    public MessageConverter messageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        converter.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
