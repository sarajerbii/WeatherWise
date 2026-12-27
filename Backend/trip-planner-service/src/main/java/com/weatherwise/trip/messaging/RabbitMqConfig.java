package com.weatherwise.trip.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RepublishMessageRecoverer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Déclare l'exchange, les queues et les bindings. La déclaration est idempotente : les éléments
 * existants (durables, sans arguments) sont réutilisés. Ne pas ajouter d'arguments à ces deux queues,
 * sinon RabbitMQ refuse la déclaration (PRECONDITION_FAILED).
 */
@Configuration
public class RabbitMqConfig {

    @Bean
    DirectExchange environmentExchange(MessagingProperties p) {
        return new DirectExchange(p.exchange(), true, false);
    }

    @Bean
    Queue airQualityQueue(MessagingProperties p) {
        return QueueBuilder.durable(p.airQualityQueue()).build();
    }

    @Bean
    Queue insightsQueue(MessagingProperties p) {
        return QueueBuilder.durable(p.insightsQueue()).build();
    }

    /** Messages invalides ou en échec : conservés ici pour analyse. */
    @Bean
    Queue errorQueue(MessagingProperties p) {
        return QueueBuilder.durable(p.errorQueue()).build();
    }

    @Bean
    Binding airQualityBinding(MessagingProperties p) {
        return BindingBuilder.bind(airQualityQueue(p)).to(environmentExchange(p)).with(p.airQualityRoutingKey());
    }

    @Bean
    Binding insightsBinding(MessagingProperties p) {
        return BindingBuilder.bind(insightsQueue(p)).to(environmentExchange(p)).with(p.tripEnvironmentRoutingKey());
    }

    /** Utilisé après 3 échecs (voir application.yml) et pour les messages invalides. */
    @Bean
    MessageRecoverer messageRecoverer(RabbitTemplate template, MessagingProperties p) {
        // "" = exchange par défaut : le routing key est le nom de la queue
        return new RepublishMessageRecoverer(template, "", p.errorQueue());
    }
}
