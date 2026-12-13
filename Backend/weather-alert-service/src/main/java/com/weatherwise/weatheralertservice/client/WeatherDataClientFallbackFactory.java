package com.weatherwise.weatheralertservice.client;

import com.weatherwise.weatheralertservice.client.dto.ForecastDto;
import com.weatherwise.weatheralertservice.client.dto.WeatherObservationPageDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Fallback Resilience4j si weather-data-service est indisponible ou en timeout.
 */
@Component
@Slf4j
public class WeatherDataClientFallbackFactory implements FallbackFactory<WeatherDataClient> {

    @Override
    public WeatherDataClient create(Throwable cause) {
        return new WeatherDataClient() {
            @Override
            public WeatherObservationPageDto getLatestObservations(Long cityId, int page, int size) {
                log.warn("Fallback weather-data-service (observations, cityId={}): {}",
                        cityId, cause != null ? cause.getMessage() : "service unavailable");
                return new WeatherObservationPageDto(List.of());
            }

            @Override
            public List<ForecastDto> getForecasts(Long cityId, String granularity, String from, String to) {
                log.warn("Fallback weather-data-service (forecasts, cityId={}): {}",
                        cityId, cause != null ? cause.getMessage() : "service unavailable");
                return List.of();
            }
        };
    }
}
