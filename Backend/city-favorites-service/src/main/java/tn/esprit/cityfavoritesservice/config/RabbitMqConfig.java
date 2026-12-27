package tn.esprit.cityfavoritesservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologie RabbitMQ : exchange de domaine partagé (producteur FavoriteAddedEvent)
 * et file dédiée à la consommation des alertes ({@code alert.*}) avec DLQ en cas d'échec.
 */
@Configuration
public class RabbitMqConfig {

    @Bean
    public TopicExchange weatherwiseEventsExchange(
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchangeName) {
        return ExchangeBuilder.topicExchange(exchangeName)
                .durable(true)
                .build();
    }

    @Bean
    public DirectExchange weatherwiseDeadLetterExchange(
            @Value("${weatherwise.rabbitmq.dlx:weatherwise.dlx}") String dlxName) {
        return ExchangeBuilder.directExchange(dlxName)
                .durable(true)
                .build();
    }

    @Bean
    public Queue alertEventsDeadLetterQueue(
            @Value("${weatherwise.rabbitmq.dlq.alert-events:city-favorites.alert-events.dlq}") String dlqName) {
        return QueueBuilder.durable(dlqName).build();
    }

    @Bean
    public Binding alertEventsDlqBinding(
            Queue alertEventsDeadLetterQueue,
            DirectExchange weatherwiseDeadLetterExchange,
            @Value("${weatherwise.rabbitmq.dlq.alert-events:city-favorites.alert-events.dlq}") String dlqName) {
        return BindingBuilder.bind(alertEventsDeadLetterQueue)
                .to(weatherwiseDeadLetterExchange)
                .with(dlqName);
    }

    @Bean
    public Queue alertEventsQueue(
            @Value("${weatherwise.rabbitmq.queue.alert-events:city-favorites.alert-events.queue}") String queueName,
            @Value("${weatherwise.rabbitmq.dlx:weatherwise.dlx}") String dlxName,
            @Value("${weatherwise.rabbitmq.dlq.alert-events:city-favorites.alert-events.dlq}") String dlqName) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(dlxName)
                .deadLetterRoutingKey(dlqName)
                .build();
    }

    @Bean
    public Binding alertEventsBinding(
            Queue alertEventsQueue,
            TopicExchange weatherwiseEventsExchange,
            @Value("${weatherwise.rabbitmq.routing-key.alert-events:alert.*}") String routingKey) {
        return BindingBuilder.bind(alertEventsQueue)
                .to(weatherwiseEventsExchange)
                .with(routingKey);
    }

    @Bean
    public MessageConverter messageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        // Désérialise directement vers le type du paramètre @RabbitListener sans dépendre du package producteur.
        converter.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
