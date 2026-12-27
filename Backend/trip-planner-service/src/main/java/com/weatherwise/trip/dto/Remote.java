package com.weatherwise.trip.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** Contrats JSON des microservices distants (seuls les champs utiles sont lus). */
public final class Remote {

    private Remote() {}

    /** City & Favorites-Service : CityResponse. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record City(Long id, String name, String country, Double latitude, Double longitude, String timezone) {}

    /** Weather-Data-Service : ForecastResponse. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Forecast(Period period, Double temperatureMin, Double temperatureMax,
                           Double precipitationProbability, Double precipitationAmount,
                           Double windSpeed, String condition) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Period(String startTime, String endTime, String granularity) {}

    /** Weather-Data-Service : page d'observations (la plus récente en premier). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ObservationPage(List<Observation> content) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Observation(String observedAt, Double temperature, Double humidity, Double windSpeed,
                              String description) {}

    /** Weather-Alert-Service : InternalActiveAlertResponse. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Alert(String parameter, String severity, Double measuredValue, Double threshold,
                        String expiresAt) {}

    /** Air-Quality-Service : AirQualityObservation. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AirQuality(Long cityId, String observedAt, String source,
                             AirIndex airQualityIndex, List<Pollutant> pollutants) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AirIndex(Integer aqiValue, String category, String dominantPollutant) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Pollutant(String type, Double value, String unit) {}
}
