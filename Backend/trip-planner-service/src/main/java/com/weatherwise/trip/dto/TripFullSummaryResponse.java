package com.weatherwise.trip.dto;

import java.time.LocalDate;
import java.util.List;

public record TripFullSummaryResponse(Long tripId, String title, LocalDate startDate, LocalDate endDate,
                                      List<Destination> destinations) {

    public record Destination(Long stopId, String destination, LocalDate arrivalDate, LocalDate departureDate,
                              Section<Remote.City> cityInformation,
                              Section<Weather> weather,
                              Section<List<Remote.Alert>> alerts,
                              Section<Remote.AirQuality> airQuality,
                              Section<InsightsResponse> insights) {}

    /** forecasts : période du séjour ; currentObservation : dernière mesure connue (humidité). */
    public record Weather(List<Remote.Forecast> forecasts, Remote.Observation currentObservation) {}
}
