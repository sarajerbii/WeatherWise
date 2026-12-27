package com.weatherwise.weatheralertservice.messaging;

import com.weatherwise.weatheralertservice.config.CityIdProperties;
import com.weatherwise.weatheralertservice.dto.EvaluateRequest;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.event.WeatherUpdatedEvent;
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
 * Consommateur asynchrone RabbitMQ des evenements "weather.updated" publies par weather-data-service.
 * Evalue automatiquement les regles actives correspondantes (idempotent via processed_events).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WeatherUpdatedListener {

    private static final String EVENT_TYPE = "weather.updated";

    private final AlertEvaluationService evaluationService;
    private final AlertRuleRepository ruleRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final CityIdProperties cityIdProperties;

    @RabbitListener(queues = "${weatherwise.rabbitmq.queue.weather-updated:weather-alert.weather.updated.queue}")
    public void handleWeatherUpdated(WeatherUpdatedEvent event) {
        if (event == null || event.cityId() == null) {
            log.warn("[RabbitMQ] Evenement weather.updated ignore : cityId manquant.");
            return;
        }
        if (event.eventId() != null && processedEventRepository.existsById(event.eventId())) {
            log.info("[RabbitMQ] Evenement weather.updated {} deja traite, ignore.", event.eventId());
            return;
        }

        String cityName = resolveCityName(event.cityId());
        if (cityName == null) {
            log.warn("[RabbitMQ] Ville inconnue pour cityId={} (eventId={}) : aucune regle active ni entree app.cities.",
                    event.cityId(), event.eventId());
            markProcessed(event.eventId(), event.cityId());
            return;
        }

        int triggered = 0;
        triggered += evaluateIfPresent(cityName, WeatherParameter.TEMPERATURE, event.temperature());
        triggered += evaluateIfPresent(cityName, WeatherParameter.HUMIDITY, event.humidity());
        triggered += evaluateIfPresent(cityName, WeatherParameter.WIND_SPEED, event.windSpeed());
        triggered += evaluateIfPresent(cityName, WeatherParameter.PRECIPITATION, event.precipitationAmount());

        markProcessed(event.eventId(), event.cityId());
        log.info("[RabbitMQ] weather.updated traite (eventId={}, cityId={}, city='{}') -> {} alerte(s) declenchee(s).",
                event.eventId(), event.cityId(), cityName, triggered);
    }

    private int evaluateIfPresent(String cityName, WeatherParameter parameter, Double value) {
        if (value == null) {
            return 0;
        }
        EvaluateResponse response = evaluationService.evaluate(new EvaluateRequest(cityName, parameter, value));
        return response.triggeredAlerts().size();
    }

    private String resolveCityName(Long cityId) {
        return ruleRepository.findFirstByActiveTrueAndCityId(cityId)
                .map(AlertRule::getCityName)
                .orElseGet(() -> cityIdProperties.resolveCityName(cityId));
    }

    private void markProcessed(String eventId, Long cityId) {
        if (eventId != null && !eventId.isBlank()) {
            processedEventRepository.save(new ProcessedEvent(eventId, EVENT_TYPE, cityId, Instant.now()));
        }
    }
}
