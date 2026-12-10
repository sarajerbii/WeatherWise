package com.weatherwise.weatheralertservice.client;

import com.weatherwise.weatheralertservice.client.dto.AirQualityObservationDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client Feign synchrone vers air-quality-service (resolu via Eureka, sans URL en dur).
 */
@FeignClient(
        name = "air-quality-service",
        fallbackFactory = AirQualityClientFallbackFactory.class
)
public interface AirQualityClient {

    @GetMapping("/api/air-quality/city/{cityId}/current")
    AirQualityObservationDto getCurrentByCity(@PathVariable("cityId") Long cityId);
}
