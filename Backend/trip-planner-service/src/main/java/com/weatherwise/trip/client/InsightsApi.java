package com.weatherwise.trip.client;

import com.weatherwise.trip.dto.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

/** Appel par le nom Eureka « weather-insights-service » (url vide = résolution par Eureka). */
@FeignClient(name = "weather-insights-service", url = "${weatherwise.services.insights-url:}")
public interface InsightsApi {

    @PostMapping("/api/insights/analyze")
    InsightsResponse analyze(@RequestBody InsightsRequest request,
                             @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization);
}
