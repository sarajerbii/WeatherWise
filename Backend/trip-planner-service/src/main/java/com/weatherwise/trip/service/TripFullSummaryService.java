package com.weatherwise.trip.service;

import com.weatherwise.trip.dto.*;
import com.weatherwise.trip.dto.Section.Status;
import com.weatherwise.trip.dto.TripFullSummaryResponse.Destination;
import com.weatherwise.trip.dto.TripFullSummaryResponse.Weather;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Scénario synchrone : Trip-Planner interroge chaque service et agrège les réponses.
 * Pas de @Transactional ici, pour ne pas garder une connexion à planner_db pendant les appels HTTP.
 */
@Service
public class TripFullSummaryService {

    private final TripService tripService;
    private final RemoteGateway remote;

    public TripFullSummaryService(TripService tripService, RemoteGateway remote) {
        this.tripService = tripService;
        this.remote = remote;
    }

    public TripFullSummaryResponse fullSummary(String userId, Long tripId, String token) {
        TripResponse trip = tripService.findById(userId, tripId);
        List<Destination> destinations = trip.stops().stream().map(s -> destination(s, token)).toList();
        return new TripFullSummaryResponse(trip.id(), trip.title(), trip.startDate(), trip.endDate(), destinations);
    }

    private Destination destination(StopResponse stop, String token) {
        // La ville d'abord : son identifiant est nécessaire à la météo et à la qualité de l'air.
        Section<Remote.City> city = remote.city(stop.cityId(), stop.cityName(), stop.country(), token);
        Long cityId = city.isOk() ? city.data().id() : stop.cityId();

        Section<Weather> weather = weather(cityId, stop, token);
        Section<List<Remote.Alert>> alerts = remote.alerts(stop.cityName(), token);
        Section<Remote.AirQuality> air = cityId == null
                ? Section.of(Status.SKIPPED, "Identifiant de ville inconnu")
                : remote.airQuality(cityId, token);

        return new Destination(stop.id(), stop.cityName(), stop.arrivalDate(), stop.departureDate(),
                city, weather, alerts, air, insights(cityId, stop.cityName(), weather, token));
    }

    private Section<Weather> weather(Long cityId, StopResponse stop, String token) {
        if (cityId == null) return Section.of(Status.SKIPPED, "Identifiant de ville inconnu");
        Section<List<Remote.Forecast>> forecasts =
                remote.forecasts(cityId, stop.arrivalDate(), stop.departureDate(), token);
        if (!forecasts.isOk()) return Section.of(forecasts.status(), forecasts.message());
        Section<Remote.Observation> observation = remote.latestObservation(cityId, token);
        return Section.ok(new Weather(forecasts.data(), observation.data()));
    }

    private Section<InsightsResponse> insights(Long cityId, String city, Section<Weather> weather, String token) {
        if (!weather.isOk()) return Section.of(Status.SKIPPED, "Prévisions indisponibles");
        Remote.Observation observation = weather.data().currentObservation();
        InsightsRequest request = InsightsRequests.from(cityId, city,
                weather.data().forecasts().stream().map(ForecastDtos::from).toList(),
                observation == null ? null : observation.humidity());
        return InsightsRequests.isComplete(request)
                ? remote.insights(request, token)
                : Section.of(Status.SKIPPED, "Mesures incomplètes (température, humidité ou vent)");
    }
}
