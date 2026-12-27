package com.weatherwise.trip.client;

import com.weatherwise.trip.dto.*;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

/** Appel par le nom Eureka « weather-data-service » (url vide = résolution par Eureka). */
@FeignClient(name = "weather-data-service", url = "${weatherwise.services.weather-data-url:}")
public interface WeatherApi {

    @GetMapping("/api/weather/forecasts")
    List<Remote.Forecast> forecasts(@RequestParam("cityId") Long cityId,
                                    @RequestParam("granularity") String granularity,
                                    @RequestParam("from") String from,
                                    @RequestParam("to") String to,
                                    @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization);

    @GetMapping("/api/weather/observations")
    Remote.ObservationPage observations(@RequestParam("cityId") Long cityId,
                                        @RequestParam("size") int size,
                                        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization);
}
