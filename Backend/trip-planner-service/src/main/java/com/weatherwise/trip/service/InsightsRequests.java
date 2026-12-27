package com.weatherwise.trip.service;

import com.weatherwise.trip.dto.ForecastDto;
import com.weatherwise.trip.dto.InsightsRequest;
import java.util.List;
import java.util.Objects;

/** Construit la requête d'analyse : température moyenne, vent et pluie maximaux du séjour. */
final class InsightsRequests {

    private InsightsRequests() {}

    static InsightsRequest from(Long cityId, String city, List<ForecastDto> forecasts, Double humidity) {
        double avg = forecasts.stream()
                .filter(f -> f.temperatureMin() != null && f.temperatureMax() != null)
                .mapToDouble(f -> (f.temperatureMin() + f.temperatureMax()) / 2.0)
                .average().orElse(Double.NaN);
        Double wind = forecasts.stream().map(ForecastDto::windSpeed)
                .filter(Objects::nonNull).max(Double::compare).orElse(null);
        Double rain = forecasts.stream().map(ForecastDto::precipitationProbability)
                .filter(Objects::nonNull).max(Double::compare).orElse(null);
        return new InsightsRequest(cityId, city, Double.isNaN(avg) ? null : avg, humidity, wind, rain);
    }

    /** Weather-Insights exige ces trois mesures : on n'invente aucune valeur. */
    static boolean isComplete(InsightsRequest r) {
        return r.temperature() != null && r.humidity() != null && r.windSpeed() != null;
    }
}
