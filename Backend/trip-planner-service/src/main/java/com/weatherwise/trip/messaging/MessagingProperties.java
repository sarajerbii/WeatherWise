package com.weatherwise.trip.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Noms RabbitMQ (section weatherwise.rabbit de application.yml). */
@ConfigurationProperties(prefix = "weatherwise.rabbit")
public record MessagingProperties(
        String exchange,
        String airQualityQueue,
        String airQualityRoutingKey,
        String insightsQueue,
        String tripEnvironmentRoutingKey,
        String errorQueue) {
}
