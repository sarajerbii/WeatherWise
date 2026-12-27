package com.weatherwise.weatheralertservice.messaging;

import com.weatherwise.weatheralertservice.config.CityIdProperties;
import com.weatherwise.weatheralertservice.dto.EvaluateRequest;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.event.AirQualityDegradedEvent;
import com.weatherwise.weatheralertservice.event.AlertTriggeredEvent;
import com.weatherwise.weatheralertservice.event.AlertTriggeredMessage;
import com.weatherwise.weatheralertservice.event.WeatherUpdatedEvent;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.model.ProcessedEvent;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import com.weatherwise.weatheralertservice.repository.AlertRuleRepository;
import com.weatherwise.weatheralertservice.repository.ProcessedEventRepository;
import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import com.weatherwise.weatheralertservice.service.AlertEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RabbitMessagingTest {

    @Mock
    private AlertEvaluationService evaluationService;
    @Mock
    private AlertRuleRepository ruleRepository;
    @Mock
    private ProcessedEventRepository processedEventRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;
    @Mock
    private WeatherAlertRepository alertRepository;

    private CityIdProperties cityIdProperties;

    @BeforeEach
    void setUp() {
        cityIdProperties = new CityIdProperties();
        cityIdProperties.setCities(Map.of("tunis", 1L, "sfax", 2L));
    }

    @Test
    void weatherUpdatedListener_evaluatesNonNullMeasurementsAndMarksProcessed() {
        WeatherUpdatedListener listener = new WeatherUpdatedListener(
                evaluationService, ruleRepository, processedEventRepository, cityIdProperties);

        AlertRule rule = new AlertRule();
        rule.setCityId(1L);
        rule.setCityName("Tunis");
        when(processedEventRepository.existsById("evt-1")).thenReturn(false);
        when(ruleRepository.findFirstByActiveTrueAndCityId(1L)).thenReturn(Optional.of(rule));
        when(evaluationService.evaluate(any())).thenReturn(new EvaluateResponse(1, List.of(), 0));

        WeatherUpdatedEvent event = new WeatherUpdatedEvent(
                "evt-1", "WeatherUpdated", 1L, "obs-1", "2026-12-21T12:00:00Z",
                41.0, 60.0, 1012.0, 25.0, 180.0, "Hot", 10.0, null, "2026-12-21T12:00:01Z");

        listener.handleWeatherUpdated(event);

        verify(evaluationService).evaluate(new EvaluateRequest("Tunis", WeatherParameter.TEMPERATURE, 41.0));
        verify(evaluationService).evaluate(new EvaluateRequest("Tunis", WeatherParameter.HUMIDITY, 60.0));
        verify(evaluationService).evaluate(new EvaluateRequest("Tunis", WeatherParameter.WIND_SPEED, 25.0));
        verify(evaluationService, never()).evaluate(argThat(r -> r.parameter() == WeatherParameter.PRECIPITATION));
        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }

    @Test
    void weatherUpdatedListener_ignoresDuplicateEventId() {
        WeatherUpdatedListener listener = new WeatherUpdatedListener(
                evaluationService, ruleRepository, processedEventRepository, cityIdProperties);
        when(processedEventRepository.existsById("evt-dup")).thenReturn(true);

        WeatherUpdatedEvent event = new WeatherUpdatedEvent(
                "evt-dup", "WeatherUpdated", 1L, "obs-1", "2026-12-21T12:00:00Z",
                41.0, null, null, null, null, null, null, null, "2026-12-21T12:00:01Z");

        listener.handleWeatherUpdated(event);

        verifyNoInteractions(evaluationService);
        verify(processedEventRepository, never()).save(any());
    }

    @Test
    void airQualityDegradedListener_resolvesCityFromCityIdWhenCityNameIsNull() {
        AirQualityDegradedListener listener = new AirQualityDegradedListener(
                evaluationService, ruleRepository, processedEventRepository, cityIdProperties);
        when(processedEventRepository.existsById("aq-1")).thenReturn(false);
        when(ruleRepository.findFirstByActiveTrueAndCityId(2L)).thenReturn(Optional.empty());
        when(evaluationService.evaluate(any())).thenReturn(new EvaluateResponse(1, List.of(), 0));

        AirQualityDegradedEvent event = new AirQualityDegradedEvent(
                "aq-1", 2L, null, 155, "UNHEALTHY", "PM2_5", "2026-12-21T12:00:00Z");

        listener.handleAirQualityDegraded(event);

        verify(evaluationService).evaluate(new EvaluateRequest("sfax", WeatherParameter.AIR_QUALITY_INDEX, 155.0));
        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }

    @Test
    void alertEventPublisher_publishesWhenEnabled_andSwallowsAmqpFailure() {
        AlertRule rule = new AlertRule();
        rule.setId(10L);
        rule.setName("Chaleur Tunis");
        rule.setCityId(1L);
        rule.setCityName("Tunis");
        rule.setParameter(WeatherParameter.TEMPERATURE);
        rule.setThreshold(35.0);

        WeatherAlert alert = new WeatherAlert();
        alert.setId(99L);
        alert.setRule(rule);
        alert.setSeverity(Severity.WARNING);
        alert.setMeasuredValue(40.0);
        alert.setMessage("Alert msg");
        alert.setTriggeredAt(LocalDateTime.now());
        alert.setExpiresAt(LocalDateTime.now().plusHours(24));

        when(alertRepository.findById(99L)).thenReturn(Optional.of(alert));

        AlertEventPublisher publisher = new AlertEventPublisher(
                rabbitTemplate, alertRepository, true, "weatherwise.events", "alert.triggered", "alert.resolved");
        publisher.onAlertTriggered(new AlertTriggeredEvent(99L, "u@test.local", "Subj", "Alert msg"));

        ArgumentCaptor<AlertTriggeredMessage> captor = ArgumentCaptor.forClass(AlertTriggeredMessage.class);
        verify(rabbitTemplate).convertAndSend(eq("weatherwise.events"), eq("alert.triggered"), captor.capture());
        assertThat(captor.getValue().alertId()).isEqualTo(99L);
        assertThat(captor.getValue().cityName()).isEqualTo("Tunis");
        assertThat(captor.getValue().parameter()).isEqualTo(WeatherParameter.TEMPERATURE);

        doThrow(new AmqpConnectException(new RuntimeException("broker down")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        assertThatCode(() -> publisher.onAlertTriggered(
                new AlertTriggeredEvent(99L, "u@test.local", "Subj", "Alert msg")))
                .doesNotThrowAnyException();
    }

    @Test
    void alertEventPublisher_skipsWhenDisabled() {
        AlertEventPublisher publisher = new AlertEventPublisher(
                rabbitTemplate, alertRepository, false, "weatherwise.events", "alert.triggered", "alert.resolved");

        publisher.onAlertTriggered(new AlertTriggeredEvent(99L, "u@test.local", "Subj", "Alert msg"));

        verifyNoInteractions(rabbitTemplate, alertRepository);
    }
}
