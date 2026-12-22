package tn.esprit.weatherdataservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "city-favorites-service")
public interface CityClient {

    @GetMapping("/api/cities/{id}")
    CityDto findById(@PathVariable("id") Long id);
}