package com.weatherwise.trip.service;

import com.weatherwise.trip.client.RemoteServiceException;
import com.weatherwise.trip.dto.*;
import com.weatherwise.trip.entity.RiskLevel;
import com.weatherwise.trip.entity.Trip;
import com.weatherwise.trip.entity.TripStop;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;

/** Prévisions par étape (Weather-Data-Service) et recommandations (Weather-Insights-Service). */
@Service
@Transactional
public class TripWeatherService {

    private static final Logger log = LoggerFactory.getLogger(TripWeatherService.class);

    private final TripService tripService;
    private final RemoteGateway remote;
    private final RiskCalculator riskCalculator;
    private final TripMapper mapper;

    public TripWeatherService(TripService tripService, RemoteGateway remote, RiskCalculator riskCalculator,
                              TripMapper mapper) {
        this.tripService = tripService;
        this.remote = remote;
        this.riskCalculator = riskCalculator;
        this.mapper = mapper;
    }

    public TripSummaryResponse summary(String userId, Long tripId, String token) {
        Trip trip = tripService.getOwned(userId, tripId);
        List<StopSummary> stopsSummary = new ArrayList<>();

        for (TripStop stop : trip.getStops()) {
            List<ForecastDto> forecasts = List.of();
            List<RecommendationItem> recommendations = List.of();

            try {
                forecasts = dailyForecast(stop, token);
                if (!forecasts.isEmpty()) {
                    stop.setWeatherSummary(riskCalculator.summarize(forecasts));
                    stop.setRiskLevel(riskCalculator.evaluate(forecasts));
                }
            } catch (RestClientException e) {
                log.warn("Prévisions indisponibles pour l'étape {}: {}", stop.getId(), e.getMessage());
            }

            if (!forecasts.isEmpty()) {
                try {
                    InsightsResponse insights = analyze(stop, forecasts, token);
                    recommendations = toRecommendationItems(insights);
                } catch (RestClientException e) {
                    log.warn("Recommandations indisponibles pour l'étape {}: {}", stop.getId(), e.getMessage());
                }
            }

            String weatherSummary = stop.getWeatherSummary();
            if (!StringUtils.hasText(weatherSummary)) {
                weatherSummary = "Prévisions météo indisponibles pour cette étape";
            }

            stopsSummary.add(new StopSummary(
                    mapper.toStop(stop),
                    forecasts,
                    recommendations,
                    stop.getRiskLevel(),
                    weatherSummary,
                    airQuality(stop, token)
            ));
        }

        RiskLevel overall = RiskLevel.max(stopsSummary.stream().map(StopSummary::riskLevel).toList());
        return new TripSummaryResponse(mapper.toResponse(trip), overall, stopsSummary);
    }

    /** Dernière mesure d'air de la ville ; null si elle est indisponible (la synthèse reste affichée). */
    private Remote.AirQuality airQuality(TripStop stop, String token) {
        Section<Remote.City> city = remote.city(stop.getCityId(), stop.getCityName(), stop.getCountry(), token);
        return city.isOk() ? remote.airQuality(city.data().id(), token).data() : null;
    }

    /** Met à jour le résumé météo et le niveau de risque de chaque étape. */
    public TripWeatherResponse refreshWeather(String userId, Long tripId, String token) {
        Trip trip = tripService.getOwned(userId, tripId);
        List<StopWeatherResponse> results = new ArrayList<>();

        for (TripStop stop : trip.getStops()) {
            try {
                List<ForecastDto> forecasts = dailyForecast(stop, token);
                if (forecasts.isEmpty()) {
                    results.add(unavailable(stop, "Aucune prévision disponible pour cette période"));
                    continue;
                }
                stop.setWeatherSummary(riskCalculator.summarize(forecasts));
                stop.setRiskLevel(riskCalculator.evaluate(forecasts));
                results.add(new StopWeatherResponse(stop.getId(), stop.getCityName(),
                        stop.getArrivalDate(), stop.getDepartureDate(),
                        stop.getWeatherSummary(), stop.getRiskLevel(), true, null, forecasts));
            } catch (RestClientException e) {
                log.warn("Prévisions indisponibles pour l'étape {} ({}): {}",
                        stop.getId(), stop.getCityName(), e.getMessage());
                results.add(unavailable(stop, "Service météo indisponible"));
            }
        }
        RiskLevel overall = RiskLevel.max(trip.getStops().stream().map(TripStop::getRiskLevel).toList());
        return new TripWeatherResponse(trip.getId(), overall, results);
    }

    /** Recommandations de voyage, étape par étape. */
    @Transactional(readOnly = true)
    public List<StopRecommendationsResponse> recommendations(String userId, Long tripId, String token) {
        Trip trip = tripService.getOwned(userId, tripId);
        List<StopRecommendationsResponse> results = new ArrayList<>();

        for (TripStop stop : trip.getStops()) {
            try {
                List<ForecastDto> forecasts = dailyForecast(stop, token);
                if (forecasts.isEmpty()) {
                    results.add(new StopRecommendationsResponse(stop.getId(), stop.getCityName(),
                            null, null, List.of(), "Aucune prévision disponible pour cette période"));
                    continue;
                }
                InsightsResponse insights = analyze(stop, forecasts, token);
                results.add(new StopRecommendationsResponse(stop.getId(), stop.getCityName(),
                        insights.comfortIndex(), insights.riskLevel(),
                        insights.recommendations() == null ? List.of() : insights.recommendations(), null));
            } catch (RestClientException e) {
                log.warn("Recommandations indisponibles pour l'étape {}: {}", stop.getId(), e.getMessage());
                results.add(new StopRecommendationsResponse(stop.getId(), stop.getCityName(),
                        null, null, List.of(), "Service de recommandations indisponible"));
            }
        }
        return results;
    }

    private List<ForecastDto> dailyForecast(TripStop stop, String token) {
        Section<Remote.City> city = remote.city(stop.getCityId(), stop.getCityName(), stop.getCountry(), token);
        if (city.status() == Section.Status.NOT_FOUND) return List.of();
        if (!city.isOk()) throw new RemoteServiceException(city.message());
        Section<List<Remote.Forecast>> result = remote.forecasts(
                city.data().id(), stop.getArrivalDate(), stop.getDepartureDate(), token);
        if (result.status() == Section.Status.NO_DATA) return List.of();
        if (!result.isOk()) throw new RemoteServiceException(result.message());
        return result.data().stream().map(ForecastDtos::from).toList();
    }

    private InsightsResponse analyze(TripStop stop, List<ForecastDto> forecasts, String token) {
        Section<Remote.City> city = remote.city(stop.getCityId(), stop.getCityName(), stop.getCountry(), token);
        if (!city.isOk()) throw new RemoteServiceException(city.message());
        Section<Remote.Observation> observation = remote.latestObservation(city.data().id(), token);
        InsightsRequest request = InsightsRequests.from(city.data().id(), stop.getCityName(), forecasts,
                observation.isOk() ? observation.data().humidity() : null);
        if (!InsightsRequests.isComplete(request)) {
            throw new RemoteServiceException("Mesures incomplètes pour l'analyse");
        }
        Section<InsightsResponse> insights = remote.insights(request, token);
        if (!insights.isOk()) throw new RemoteServiceException(insights.message());
        return insights.data();
    }

    private StopWeatherResponse unavailable(TripStop s, String message) {
        return new StopWeatherResponse(s.getId(), s.getCityName(), s.getArrivalDate(), s.getDepartureDate(),
                s.getWeatherSummary(), s.getRiskLevel(), false, message, List.of());
    }

    private List<RecommendationItem> toRecommendationItems(InsightsResponse insights) {
        if (insights == null || insights.recommendations() == null) {
            return List.of();
        }
        return insights.recommendations().stream()
                .map(r -> new RecommendationItem(r.category(), r.message(), insights.comfortIndex(), insights.riskLevel()))
                .toList();
    }
}
