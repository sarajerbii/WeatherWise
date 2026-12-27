package com.weatherwise.airquality.client;

import com.weatherwise.airquality.dto.CityDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Client OpenFeign : on déclare seulement l'interface, Spring écrit l'appel HTTP.
// "city-favorites-service" = le nom du service dans Eureka (spring.application.name d'Aziz)
@FeignClient(name = "city-favorites-service")
public interface CityFeignClient {

    // GET http://city-favorites-service/api/cities/{id}
    @GetMapping("/api/cities/{id}")
    CityDTO getCityById(@PathVariable("id") Long id);
}
