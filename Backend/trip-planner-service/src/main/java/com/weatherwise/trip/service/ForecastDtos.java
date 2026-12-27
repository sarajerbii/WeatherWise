package com.weatherwise.trip.service;

import com.weatherwise.trip.dto.ForecastDto;
import com.weatherwise.trip.dto.Remote;

final class ForecastDtos {

    private ForecastDtos() {}

    static ForecastDto from(Remote.Forecast f) {
        return new ForecastDto(f.temperatureMin(), f.temperatureMax(), f.precipitationProbability(),
                f.precipitationAmount(), f.windSpeed(), f.condition());
    }
}
