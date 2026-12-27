package com.weatherwise.trip.service;

import com.weatherwise.trip.client.*;
import com.weatherwise.trip.dto.*;
import com.weatherwise.trip.dto.Section.Status;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Point unique des appels synchrones vers les autres microservices. */
@Component
public class RemoteGateway {

    private final CityApi cityApi;
    private final WeatherApi weatherApi;
    private final AlertApi alertApi;
    private final AirQualityApi airApi;
    private final InsightsApi insightsApi;

    public RemoteGateway(CityApi cityApi, WeatherApi weatherApi, AlertApi alertApi,
                         AirQualityApi airApi, InsightsApi insightsApi) {
        this.cityApi = cityApi;
        this.weatherApi = weatherApi;
        this.alertApi = alertApi;
        this.airApi = airApi;
        this.insightsApi = insightsApi;
    }

    /** Par identifiant si l'étape en a un, sinon par nom exact (et pays en cas d'homonymes). */
    public Section<Remote.City> city(Long cityId, String name, String country, String token) {
        String auth = RemoteCalls.bearer(token);
        if (cityId != null) {
            return RemoteCalls.call("city-favorites-service", () -> cityApi.findById(cityId, auth));
        }
        Section<List<Remote.City>> found =
                RemoteCalls.call("city-favorites-service", () -> cityApi.search(name, auth));
        if (!found.isOk()) return Section.of(found.status(), found.message());

        List<Remote.City> matches = found.data().stream()
                .filter(c -> c.name() != null && c.name().equalsIgnoreCase(name.trim()))
                .toList();
        if (matches.size() > 1 && country != null) {
            matches = matches.stream().filter(c -> country.equalsIgnoreCase(c.country())).toList();
        }
        if (matches.size() != 1) {
            return Section.of(Status.NOT_FOUND, "Ville introuvable ou ambiguë : " + name);
        }
        return Section.ok(matches.get(0));
    }

    public Section<List<Remote.Forecast>> forecasts(Long cityId, LocalDate from, LocalDate to, String token) {
        Section<List<Remote.Forecast>> result = RemoteCalls.call("weather-data-service",
                () -> weatherApi.forecasts(cityId, "DAILY",
                        from + "T00:00:00Z", to.plusDays(1) + "T00:00:00Z", RemoteCalls.bearer(token)));
        if (result.isOk() && result.data().isEmpty()) {
            return Section.of(Status.NO_DATA, "Aucune prévision pour cette période");
        }
        return result;
    }

    public Section<Remote.Observation> latestObservation(Long cityId, String token) {
        Section<Remote.ObservationPage> page = RemoteCalls.call("weather-data-service",
                () -> weatherApi.observations(cityId, 1, RemoteCalls.bearer(token)));
        if (!page.isOk()) return Section.of(page.status(), page.message());
        List<Remote.Observation> content = page.data().content();
        return content == null || content.isEmpty()
                ? Section.of(Status.NO_DATA, "Aucune observation")
                : Section.ok(content.get(0));
    }

    public Section<List<Remote.Alert>> alerts(String city, String token) {
        return RemoteCalls.call("weather-alert-service", () -> alertApi.active(city, RemoteCalls.bearer(token)));
    }

    public Section<Remote.AirQuality> airQuality(Long cityId, String token) {
        Section<Remote.AirQuality> result = RemoteCalls.call("air-quality-service",
                () -> airApi.current(cityId, RemoteCalls.bearer(token)));
        return result.status() == Status.NOT_FOUND
                ? Section.of(Status.NO_DATA, "Aucune mesure de qualité de l'air pour cette ville")
                : result;
    }

    public Section<InsightsResponse> insights(InsightsRequest request, String token) {
        return RemoteCalls.call("weather-insights-service",
                () -> insightsApi.analyze(request, RemoteCalls.bearer(token)));
    }
}
