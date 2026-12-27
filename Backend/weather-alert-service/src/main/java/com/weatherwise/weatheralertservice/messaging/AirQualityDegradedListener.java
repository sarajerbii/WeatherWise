package com.weatherwise.weatheralertservice.messaging;

import com.weatherwise.weatheralertservice.config.CityIdProperties;
import com.weatherwise.weatheralertservice.dto.EvaluateRequest;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.event.AirQualityDegradedEvent;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.model.ProcessedEvent;
import com.weatherwise.weatheralertservice.repository.AlertRuleRepository;
import com.weatherwise.weatheralertservice.repository.ProcessedEventRepository;
import com.weatherwise.weatheralertservice.service.AlertEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consommateur asynchrone RabbitMQ des evenements "airquality.degraded" publies par air-quality-service.
 * Evalue automatiquement les regles AIR_QUALITY_INDEX de la ville concernee (idempotent via processed_events).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AirQualityDegradedListener {

    private static final String EVENT_TYPE = "airquality.degraded";

    private final AlertEvaluationService evaluationService;
    private final AlertRuleRepository ruleRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final CityIdProperties cityIdProperties;

    @RabbitListener(queues = "${weatherwise.rabbitmq.queue.air-quality-degraded:weather-alert.airquality.degraded.queue}")
    public void handleAirQualityDegraded(AirQualityDegradedEvent event) {
        if (event == null || event.aqiValue() == null || (event.cityId() == null && isBlank(event.cityName()))) {
            log.warn("[RabbitMQ] Evenement airquality.degraded ignore : donnees incompletes.");
            return;
        }
        if (event.eventId() != null && processedEventRepository.existsById(event.eventId())) {
            log.info("[RabbitMQ] Evenement airquality.degraded {} deja traite, ignore.", event.eventId());
            return;
        }

        String cityName = resolveCityName(event.cityId(), event.cityName());
        if (cityName == null) {
            log.warn("[RabbitMQ] Ville inconnue pour airquality.degraded (cityId={}, eventId={}).",
                    event.cityId(), event.eventId());
            markProcessed(event.eventId(), event.cityId());
            return;
        }

        EvaluateResponse response = evaluationService.evaluate(
                new EvaluateRequest(cityName, WeatherParameter.AIR_QUALITY_INDEX, event.aqiValue().doubleValue()));

        markProcessed(event.eventId(), event.cityId());
        log.info("[RabbitMQ] airquality.degraded traite (eventId={}, city='{}', aqi={}) -> {} alerte(s) declenchee(s).",
                event.eventId(), cityName, event.aqiValue(), response.triggeredAlerts().size());
    }

    private String resolveCityName(Long cityId, String providedCityName) {
        if (!isBlank(providedCityName)) {
            return providedCityName.trim();
        }
        if (cityId == null) {
            return null;
        }
        return ruleRepository.findFirstByActiveTrueAndCityId(cityId)
                .map(AlertRule::getCityName)
                .orElseGet(() -> cityIdProperties.resolveCityName(cityId));
    }

    private void markProcessed(String eventId, Long cityId) {
        if (!isBlank(eventId)) {
            processedEventRepository.save(new ProcessedEvent(eventId, EVENT_TYPE, cityId, Instant.now()));
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
