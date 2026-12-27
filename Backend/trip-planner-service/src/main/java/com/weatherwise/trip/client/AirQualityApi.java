package com.weatherwise.trip.client;

import com.weatherwise.trip.dto.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

/** Appel par le nom Eureka « air-quality-service » (url vide = résolution par Eureka). */
@FeignClient(name = "air-quality-service", url = "${weatherwise.services.air-quality-url:}")
public interface AirQualityApi {

    @GetMapping("/api/air-quality/city/{cityId}/current")
    Remote.AirQuality current(@PathVariable("cityId") Long cityId,
                              @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization);
}
