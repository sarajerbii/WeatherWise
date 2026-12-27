package tn.esprit.cityfavoritesservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.cityfavoritesservice.dto.WeatherObservationDTO;

/**
 * Appel synchrone à Weather-Data-Service pour récupérer la météo d'une ville
 * (dernière observation connue). Résolution via Eureka ; jeton Client Credentials
 * ajouté par {@link ServiceTokenFeignInterceptor}.
 */
@FeignClient(name = "weather-data-service")
public interface WeatherDataClient {

    @GetMapping("/api/weather/observations/latest")
    WeatherObservationDTO latestObservation(@RequestParam Long cityId);
}
