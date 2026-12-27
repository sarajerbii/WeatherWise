package com.weatherwise.weatheralertservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolution temporaire nom de ville -> cityId (car weather-data et air-quality attendent un Long cityId).
 * TODO: remplacer par un appel Feign vers city-favorites-service quand l'endpoint par nom sera disponible.
 */
@Component
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class CityIdProperties {

    private Map<String, Long> cities = new HashMap<>();

    public Long resolveCityId(String cityName, Long ruleCityId) {
        if (ruleCityId != null) {
            return ruleCityId;
        }
        if (cityName == null || cityName.isBlank()) {
            return null;
        }
        String normalized = cityName.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Long> entry : cities.entrySet()) {
            if (entry.getKey().trim().toLowerCase(Locale.ROOT).equals(normalized)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public String resolveCityName(Long cityId) {
        if (cityId == null) {
            return null;
        }
        for (Map.Entry<String, Long> entry : cities.entrySet()) {
            if (cityId.equals(entry.getValue())) {
                return entry.getKey().trim();
            }
        }
        return null;
    }
}
