package com.weatherwise.weatheralertservice.service;

import com.weatherwise.weatheralertservice.client.AirQualityClient;
import com.weatherwise.weatheralertservice.client.WeatherDataClient;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Detection automatique planifiee :
 * pour chaque couple distinct (ville, parametre) des regles actives,
 * interroge weather-data-service ou air-quality-service via OpenFeign (load-balance Eureka),
 * puis delegue a AlertEvaluationService (qui declenche la notification e-mail asynchrone).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AlertDetectionScheduler {

    private final AlertRuleRepository ruleRepository;
    private final WeatherDataClient weatherDataClient;
    private final AirQualityClient airQualityClient;
    private final AlertEvaluationService evaluationService;
    private final CityIdProperties cityIdProperties;

    @Value("${app.scheduler.enabled:true}")
    private boolean enabled;

    @Scheduled(
            fixedDelayString = "${app.scheduler.fixed-delay-ms:60000}",
            initialDelayString = "${app.scheduler.initial-delay-ms:15000}"
    )
    public void runDetectionCycle() {
        if (!enabled) {
            return;
        }

        List<AlertRule> activeRules = ruleRepository.findByActiveTrue();
        if (activeRules.isEmpty()) {
            log.info("[Scheduler] Cycle termine : aucune regle active.");
            return;
        }

        // Regrouper par couple distinct (ville, parametre)
        Map<TargetKey, TargetCity> targets = new LinkedHashMap<>();
        for (AlertRule rule : activeRules) {
            if (rule.getCityName() == null || rule.getCityName().isBlank() || rule.getParameter() == null) {
                continue;
            }
            TargetKey key = new TargetKey(rule.getCityName().trim().toLowerCase(Locale.ROOT), rule.getParameter());
            targets.compute(key, (k, existing) -> {
                if (existing == null) {
                    return new TargetCity(rule.getCityName().trim(), rule.getCityId(), rule.getParameter());
                }
                Long resolvedId = existing.cityId() != null ? existing.cityId() : rule.getCityId();
                return new TargetCity(existing.cityName(), resolvedId, existing.parameter());
            });
        }

        log.info("[Scheduler] Debut du cycle : {} couple(s) (ville, parametre) a verifier.", targets.size());

        int evaluatedCount = 0;
        int triggeredCount = 0;
        int unavailableCount = 0;

        for (TargetCity target : targets.values()) {
            Long cityId = cityIdProperties.resolveCityId(target.cityName(), target.cityId());
            if (cityId == null) {
                log.warn("[Scheduler] cityId inconnu pour '{}' ({}) — renseignez cityId sur la regle ou dans app.cities.",
                        target.cityName(), target.parameter());
                unavailableCount++;
                continue;
            }

            Double measuredValue = fetchMeasurement(cityId, target.parameter());
            if (measuredValue == null) {
                log.warn("[Scheduler] Aucune mesure disponible pour city='{}' (cityId={}), param={}.",
                        target.cityName(), cityId, target.parameter());
                unavailableCount++;
                continue;
            }

            EvaluateResponse result = evaluationService.evaluate(
                    new EvaluateRequest(target.cityName(), target.parameter(), measuredValue));
            evaluatedCount++;
            triggeredCount += result.triggeredAlerts().size();

            log.info("[Scheduler] city='{}' (cityId={}), param={}, valeur={} -> {} alerte(s) declenchee(s), {} deja active(s).",
                    target.cityName(), cityId, target.parameter(), measuredValue,
                    result.triggeredAlerts().size(), result.skippedAlreadyActive());
        }

        log.info("[Scheduler] Fin du cycle : {} evalue(s), {} alerte(s) declenchee(s), {} indisponible(s).",
                evaluatedCount, triggeredCount, unavailableCount);
    }

    private Double fetchMeasurement(Long cityId, WeatherParameter parameter) {
        if (parameter.isAirQuality()) {
            return fetchAirQualityValue(cityId, parameter);
        }
        return fetchWeatherValue(cityId, parameter);
    }

    private Double fetchWeatherValue(Long cityId, WeatherParameter parameter) {
        if (parameter == WeatherParameter.PRECIPITATION) {
            Instant from = Instant.now().truncatedTo(ChronoUnit.HOURS);
            Instant to = from.plus(1, ChronoUnit.HOURS);
            List<ForecastDto> forecasts = weatherDataClient.getForecasts(cityId, "HOURLY", from.toString(), to.toString());
            if (forecasts == null || forecasts.isEmpty()) {
                return null;
            }
            return forecasts.get(0).precipitationAmount();
        }

        WeatherObservationPageDto page = weatherDataClient.getLatestObservations(cityId, 0, 1);
        if (page == null || page.content() == null || page.content().isEmpty()) {
            return null;
        }
        WeatherObservationDto obs = page.content().get(0);
        return switch (parameter) {
            case TEMPERATURE -> obs.temperature();
            case WIND_SPEED -> obs.windSpeed();
            case HUMIDITY -> obs.humidity();
            default -> null;
        };
    }

    private Double fetchAirQualityValue(Long cityId, WeatherParameter parameter) {
        AirQualityObservationDto obs = airQualityClient.getCurrentByCity(cityId);
        if (obs == null) {
            return null;
        }
        if (parameter == WeatherParameter.AIR_QUALITY_INDEX) {
            return (obs.airQualityIndex() != null && obs.airQualityIndex().aqiValue() != null)
                    ? obs.airQualityIndex().aqiValue().doubleValue()
                    : null;
        }
        if (obs.pollutants() == null) {
            return null;
        }
        String expectedType = toPollutantTypeName(parameter);
        return obs.pollutants().stream()
                .filter(p -> p.type() != null && p.type().equalsIgnoreCase(expectedType))
                .map(PollutantDto::value)
                .filter(v -> v != null)
                .findFirst()
                .orElse(null);
    }

    private String toPollutantTypeName(WeatherParameter parameter) {
        return switch (parameter) {
            case PM25 -> "PM2_5";
            default -> parameter.name();
        };
    }

    private record TargetKey(String normalizedCity, WeatherParameter parameter) {}

    private record TargetCity(String cityName, Long cityId, WeatherParameter parameter) {}
}
