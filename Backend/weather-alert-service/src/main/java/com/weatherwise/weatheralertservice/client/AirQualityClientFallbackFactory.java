package com.weatherwise.weatheralertservice.client;

import com.weatherwise.weatheralertservice.client.dto.AirQualityObservationDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Fallback Resilience4j si air-quality-service est indisponible ou en timeout.
 */
@Component
@Slf4j
public class AirQualityClientFallbackFactory implements FallbackFactory<AirQualityClient> {

    @Override
    public AirQualityClient create(Throwable cause) {
        return cityId -> {
            log.warn("Fallback air-quality-service (current, cityId={}): {}",
                    cityId, cause != null ? cause.getMessage() : "service unavailable");
            return null;
        };
    }
}
