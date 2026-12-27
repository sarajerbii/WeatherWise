package com.weatherwise.airquality.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.airquality.client.CityClient;
import com.weatherwise.airquality.client.OpenMeteoClient;
import com.weatherwise.airquality.config.RabbitMQConfig;
import com.weatherwise.airquality.entity.AirQualityIndex;
import com.weatherwise.airquality.entity.AirQualityObservation;
import com.weatherwise.airquality.event.AirQualityEvent;
import com.weatherwise.airquality.event.AirQualityUpdatedEvent;
import com.weatherwise.airquality.producer.AirQualityEventPublisher;
import com.weatherwise.airquality.repository.AirQualityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** air.quality.updated (Trip-Planner) est publié sans modifier airquality.degraded (Weather-Alert). */
class AirQualityUpdatedPublishingTest {

    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final AirQualityRepository repository = mock(AirQualityRepository.class);
    private AirQualityService service;

    @BeforeEach
    void setUp() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        service = new AirQualityService(repository, mock(OpenMeteoClient.class), mock(CityClient.class),
                new AirQualityEventPublisher(rabbit, "weatherwise.events", "airquality.degraded",
                        "weatherwise.environment.exchange", "air.quality.updated"));
    }

    @ParameterizedTest
    @CsvSource({"40,40,GOOD,LOW", "100,100,MODERATE,LOW", "120,120,UNHEALTHY_SENSITIVE,MODERATE",
            "151,151,UNHEALTHY,HIGH", "620,500,HAZARDOUS,HIGH"})
    void publishesTheJsonExpectedByTripPlanner(int measured, int aqi, String category, String risk) throws Exception {
        service.create(observation("Tunis", measured));

        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(rabbit).convertAndSend(eq("weatherwise.environment.exchange"), eq("air.quality.updated"), sent.capture());
        byte[] body = new RabbitMQConfig().messageConverter()
                .toMessage(sent.getValue(), new MessageProperties()).getBody();
        JsonNode expected = new ObjectMapper().readTree("""
                {"eventType":"AirQualityUpdated","city":"Tunis","aqi":%d,"category":"%s",
                 "riskLevel":"%s","timestamp":"2026-12-26T10:30"}""".formatted(aqi, category, risk));
        assertThat(new ObjectMapper().readTree(body)).isEqualTo(expected);
    }

    @Test
    void degradedEventIsStillPublishedOnlyAboveThreshold() {
        service.create(observation("Tunis", 100));
        verify(rabbit, never()).convertAndSend(eq("weatherwise.events"), anyString(), any(Object.class));

        service.create(observation("Tunis", 101));
        verify(rabbit).convertAndSend(eq("weatherwise.events"), eq("airquality.degraded"), any(AirQualityEvent.class));
    }

    @Test
    void withoutCityNameNothingIsSentToTripPlanner() {
        service.create(observation(null, 40));
        verify(rabbit, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void brokerFailureDoesNotBreakCreation() {
        doThrow(new AmqpConnectException(new RuntimeException("arrêté")))
                .when(rabbit).convertAndSend(anyString(), anyString(), any(AirQualityUpdatedEvent.class));
        assertThat(service.create(observation("Tunis", 120))).isNotNull();
        verify(rabbit).convertAndSend(eq("weatherwise.events"), eq("airquality.degraded"), any(AirQualityEvent.class));
    }

    private AirQualityObservation observation(String city, int aqi) {
        AirQualityIndex index = new AirQualityIndex();
        index.setAqiValue(aqi);
        AirQualityObservation observation = new AirQualityObservation();
        observation.setCityId(1L);
        observation.setCityName(city);
        observation.setObservedAt(LocalDateTime.parse("2026-12-26T10:30:00"));
        observation.setAirQualityIndex(index);
        return observation;
    }
}
