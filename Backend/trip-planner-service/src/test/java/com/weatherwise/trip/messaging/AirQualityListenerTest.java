package com.weatherwise.trip.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.weatherwise.trip.service.TripEnvironmentService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AirQualityListenerTest {

    @Mock TripEnvironmentService service;
    @Mock TripEnvironmentProducer producer;
    @Mock MessageRecoverer recoverer;
    AirQualityListener listener;

    @BeforeEach
    void setUp() {
        listener = new AirQualityListener(new ObjectMapper().registerModule(new JavaTimeModule()),
                Validation.buildDefaultValidatorFactory().getValidator(), service, producer, recoverer);
    }

    private Message message(String body) {
        return new Message(body.getBytes(StandardCharsets.UTF_8), new MessageProperties());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ceci n'est pas du JSON",
            "null",
            "{\"eventType\":\"AirQualityUpdated\",\"city\":\"\",\"aqi\":-1}"})
    void invalidMessageGoesToErrorQueue(String body) {
        listener.onMessage(message(body));

        verify(recoverer).recover(any(), any());
        verifyNoInteractions(service, producer);
    }

    @Test
    void validMessageIsProcessed() {
        listener.onMessage(message("""
                {"eventType":"AirQualityUpdated","city":"Tunis","aqi":120,"category":"Unhealthy",
                 "riskLevel":"MODERATE","timestamp":"2026-12-26T10:30:00"}"""));

        verify(service).apply(any());
        verifyNoInteractions(recoverer);
    }
}
