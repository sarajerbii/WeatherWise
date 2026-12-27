package com.weatherwise.trip.messaging;

import com.weatherwise.trip.messaging.event.TripEnvironmentalDataUpdatedEvent;
import com.weatherwise.trip.service.TripEnvironmentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Vrai RabbitMQ, base simulée. Queues et exchange de test : les vraies queues ne sont pas touchées.
 * Lancer : mvn test -Drabbit.it=true
 */
@EnabledIfSystemProperty(named = "rabbit.it", matches = "true")
@SpringBootTest(classes = RabbitMqIntegrationTest.TestApp.class, properties = {
        "weatherwise.rabbit.exchange=it.exchange",
        "weatherwise.rabbit.air-quality-queue=it.air",
        "weatherwise.rabbit.insights-queue=it.insights",
        "weatherwise.rabbit.error-queue=it.errors"})
class RabbitMqIntegrationTest {

    @Configuration
    @EnableConfigurationProperties(MessagingProperties.class)
    @ImportAutoConfiguration({RabbitAutoConfiguration.class, JacksonAutoConfiguration.class,
            ValidationAutoConfiguration.class})
    @Import({RabbitMqConfig.class, AirQualityListener.class, TripEnvironmentProducer.class})
    static class TestApp {}

    @Autowired RabbitTemplate template;
    @Autowired AmqpAdmin admin;
    @MockBean TripEnvironmentService service;

    @Test
    void consumesThenPublishes() {
        when(service.apply(any())).thenReturn(List.of(new TripEnvironmentalDataUpdatedEvent(
                "TripEnvironmentalDataUpdated", 1L, "Tunis", 120, "Unhealthy", "MODERATE",
                LocalDateTime.parse("2026-12-26T10:30:00"))));

        template.convertAndSend("it.exchange", "air.quality.updated", """
                {"eventType":"AirQualityUpdated","city":"Tunis","aqi":120,"category":"Unhealthy",
                 "riskLevel":"MODERATE","timestamp":"2026-12-26T10:30:00"}""");

        Message out = template.receive("it.insights", 10_000);
        assertThat(out).isNotNull();
        assertThat(new String(out.getBody())).contains("TripEnvironmentalDataUpdated", "\"tripId\":1");
    }

    @AfterEach
    void cleanUp() {
        List.of("it.air", "it.insights", "it.errors").forEach(admin::deleteQueue);
        admin.deleteExchange("it.exchange");
    }
}
