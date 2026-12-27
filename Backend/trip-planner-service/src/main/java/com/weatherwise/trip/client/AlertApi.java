package com.weatherwise.trip.client;

import com.weatherwise.trip.dto.*;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

/** Appel par le nom Eureka « weather-alert-service » (url vide = résolution par Eureka). */
@FeignClient(name = "weather-alert-service", url = "${weatherwise.services.alert-url:}")
public interface AlertApi {

    @GetMapping("/api/alerts/internal/active")
    List<Remote.Alert> active(@RequestParam("city") String city,
                              @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization);
}
