package com.weatherwise.weatheralertservice.client;

import com.weatherwise.weatheralertservice.client.dto.ForecastDto;
import com.weatherwise.weatheralertservice.client.dto.WeatherObservationPageDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Client Feign synchrone vers weather-data-service (resolu via Eureka, sans URL en dur).
 */
@FeignClient(
        name = "weather-data-service",
        fallbackFactory = WeatherDataClientFallbackFactory.class
)
public interface WeatherDataClient {

    @GetMapping("/api/weather/observations")
    WeatherObservationPageDto getLatestObservations(
            @RequestParam("cityId") Long cityId,
            @RequestParam("page") int page,
            @RequestParam("size") int size
    );

    @GetMapping("/api/weather/forecasts")
    List<ForecastDto> getForecasts(
            @RequestParam("cityId") Long cityId,
            @RequestParam("granularity") String granularity,
            @RequestParam("from") String from,
            @RequestParam("to") String to
    );
}
