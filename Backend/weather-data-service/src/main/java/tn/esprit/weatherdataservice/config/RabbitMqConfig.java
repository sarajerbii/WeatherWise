package tn.esprit.weatherdataservice.config;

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
 * Topologie RabbitMQ dédiée à Weather-Data-Service :
 * déclare sa propre file durable liée à {@code favorite.added} ainsi qu'une DLQ en cas d'échec après retries.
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
    public Queue favoriteAddedDeadLetterQueue(
            @Value("${weatherwise.rabbitmq.dlq.favorite-added:weather-data.favorite.added.dlq}") String dlqName) {
        return QueueBuilder.durable(dlqName).build();
    }

    @Bean
    public Binding favoriteAddedDlqBinding(
            Queue favoriteAddedDeadLetterQueue,
            DirectExchange weatherwiseDeadLetterExchange,
            @Value("${weatherwise.rabbitmq.dlq.favorite-added:weather-data.favorite.added.dlq}") String dlqName) {
        return BindingBuilder.bind(favoriteAddedDeadLetterQueue)
                .to(weatherwiseDeadLetterExchange)
                .with(dlqName);
    }

    @Bean
    public Queue favoriteAddedQueue(
            @Value("${weatherwise.rabbitmq.queue.favorite-added:weather-data.favorite.added.queue}") String queueName,
            @Value("${weatherwise.rabbitmq.dlx:weatherwise.dlx}") String dlxName,
            @Value("${weatherwise.rabbitmq.dlq.favorite-added:weather-data.favorite.added.dlq}") String dlqName) {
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
        return BindingBuilder.bind(favoriteAddedQueue)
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
