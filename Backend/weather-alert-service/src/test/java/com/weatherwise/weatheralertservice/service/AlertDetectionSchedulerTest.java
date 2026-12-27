package com.weatherwise.weatheralertservice.service;

import com.weatherwise.weatheralertservice.client.AirQualityClient;
import com.weatherwise.weatheralertservice.client.WeatherDataClient;
import com.weatherwise.weatheralertservice.client.dto.AirQualityIndexDto;
import com.weatherwise.weatheralertservice.client.dto.AirQualityObservationDto;
import com.weatherwise.weatheralertservice.client.dto.ForecastDto;
import com.weatherwise.weatheralertservice.client.dto.PollutantDto;
import com.weatherwise.weatheralertservice.client.dto.WeatherObservationDto;
import com.weatherwise.weatheralertservice.client.dto.WeatherObservationPageDto;
import com.weatherwise.weatheralertservice.config.CityIdProperties;
import com.weatherwise.weatheralertservice.dto.EvaluateRequest;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.repository.AlertRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertDetectionSchedulerTest {

    @Mock
    private AlertRuleRepository ruleRepository;
    @Mock
    private WeatherDataClient weatherDataClient;
    @Mock
    private AirQualityClient airQualityClient;
    @Mock
    private AlertEvaluationService evaluationService;

    private AlertDetectionScheduler scheduler;

    @BeforeEach
    void setUp() {
        CityIdProperties cityIdProperties = new CityIdProperties();
        cityIdProperties.setCities(Map.of("tunis", 1L));
        scheduler = new AlertDetectionScheduler(
                ruleRepository, weatherDataClient, airQualityClient, evaluationService, cityIdProperties);
        ReflectionTestUtils.setField(scheduler, "enabled", true);
    }

    @Test
    void runDetectionCycle_evaluatesWeatherAndAirQualityDistinctPairs() {
        AlertRule tempRule1 = rule("Tunis", null, WeatherParameter.TEMPERATURE);
        AlertRule tempRule2 = rule("tunis", null, WeatherParameter.TEMPERATURE);
        AlertRule precipRule = rule("Tunis", 1L, WeatherParameter.PRECIPITATION);
        AlertRule aqiRule = rule("Tunis", null, WeatherParameter.AIR_QUALITY_INDEX);
        AlertRule pm25Rule = rule("Tunis", null, WeatherParameter.PM25);

        when(ruleRepository.findByActiveTrue()).thenReturn(List.of(tempRule1, tempRule2, precipRule, aqiRule, pm25Rule));
        when(weatherDataClient.getLatestObservations(1L, 0, 1))
                .thenReturn(new WeatherObservationPageDto(List.of(
                        new WeatherObservationDto("obs-1", 1L, Instant.now(), 39.5, 45.0, 1012.0, 20.0, 90.0, "Hot"))));
        when(weatherDataClient.getForecasts(eq(1L), eq("HOURLY"), anyString(), anyString()))
                .thenReturn(List.of(new ForecastDto("fc-1", 1L, null, 20.0, 30.0, 80.0, 14.2, 15.0, "Rain")));
        when(airQualityClient.getCurrentByCity(1L))
                .thenReturn(new AirQualityObservationDto(
                        "aq-1", 1L, "Tunis", LocalDateTime.now(), "Open-Meteo", null,
                        List.of(new PollutantDto("PM2_5", 58.4, "µg/m³")),
                        new AirQualityIndexDto(145, "UNHEALTHY_SENSITIVE", "PM2_5")));
        when(evaluationService.evaluate(any())).thenReturn(new EvaluateResponse(1, List.of(), 0));

        scheduler.runDetectionCycle();

        // Distinct (Tunis, TEMPERATURE) called only once even with 2 rules
        verify(weatherDataClient, times(1)).getLatestObservations(1L, 0, 1);
        verify(evaluationService).evaluate(new EvaluateRequest("Tunis", WeatherParameter.TEMPERATURE, 39.5));
        verify(evaluationService).evaluate(new EvaluateRequest("Tunis", WeatherParameter.PRECIPITATION, 14.2));
        verify(evaluationService).evaluate(new EvaluateRequest("Tunis", WeatherParameter.AIR_QUALITY_INDEX, 145.0));
        verify(evaluationService).evaluate(new EvaluateRequest("Tunis", WeatherParameter.PM25, 58.4));
    }

    @Test
    void runDetectionCycle_skipsGracefullyWhenFallbackReturnsEmptyOrNull() {
        AlertRule tempRule = rule("Tunis", 1L, WeatherParameter.TEMPERATURE);
        AlertRule aqiRule = rule("Tunis", 1L, WeatherParameter.AIR_QUALITY_INDEX);

        when(ruleRepository.findByActiveTrue()).thenReturn(List.of(tempRule, aqiRule));
        when(weatherDataClient.getLatestObservations(1L, 0, 1)).thenReturn(new WeatherObservationPageDto(List.of()));
        when(airQualityClient.getCurrentByCity(1L)).thenReturn(null);

        scheduler.runDetectionCycle();

        verify(evaluationService, never()).evaluate(any());
    }

    private AlertRule rule(String cityName, Long cityId, WeatherParameter parameter) {
        AlertRule r = new AlertRule();
        r.setCityName(cityName);
        r.setCityId(cityId);
        r.setParameter(parameter);
        r.setActive(true);
        return r;
    }
}
