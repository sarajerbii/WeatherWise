package com.weatherwise.trip.client;

import com.weatherwise.trip.dto.*;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

/** Appel par le nom Eureka « city-favorites-service » (url vide = résolution par Eureka). */
@FeignClient(name = "city-favorites-service", url = "${weatherwise.services.city-url:}")
public interface CityApi {

    @GetMapping("/api/cities/{id}")
    Remote.City findById(@PathVariable("id") Long id,
                         @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization);

    @GetMapping("/api/cities/search")
    List<Remote.City> search(@RequestParam("name") String name,
                             @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization);
}
