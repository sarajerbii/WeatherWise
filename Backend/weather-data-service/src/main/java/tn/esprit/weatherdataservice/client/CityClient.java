package tn.esprit.weatherdataservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.weatherdataservice.client.dto.CityDTO;

/**
 * Appel synchrone à City & Favorites-Service (résolution d'une ville par son cityId).
 * Le service est résolu via Eureka ; le jeton Client Credentials est ajouté par
 * {@link ServiceTokenFeignInterceptor}.
 */
@FeignClient(name = "city-favorites-service")
public interface CityClient {

    @GetMapping("/api/cities/{id}")
    CityDTO getCity(@PathVariable Long id);
}
