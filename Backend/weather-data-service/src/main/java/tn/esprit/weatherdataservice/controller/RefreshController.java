package tn.esprit.weatherdataservice.controller;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.weatherdataservice.client.CityClient;
import tn.esprit.weatherdataservice.client.CityDto;
import tn.esprit.weatherdataservice.dto.RefreshRequest;
import tn.esprit.weatherdataservice.event.FavoriteAddedEvent;
import tn.esprit.weatherdataservice.service.WeatherCacheService;

/** Actualise la météo et les prévisions d'une ville à la demande du frontend (même traitement que favorite.added). */
@RestController
@RequestMapping("/api/weather")
public class RefreshController {

    private final CityClient cityClient;
    private final WeatherCacheService cacheService;

    public RefreshController(CityClient cityClient, WeatherCacheService cacheService) {
        this.cityClient = cityClient;
        this.cacheService = cacheService;
    }

    @PostMapping("/refresh")
    public Map<String, Object> refresh(@Valid @RequestBody RefreshRequest request) {
        CityDto city = cityClient.findById(request.cityId());
        cacheService.cacheWeatherForFavorite(new FavoriteAddedEvent(
                UUID.randomUUID().toString(), null, city.id(), city.name(), city.latitude(), city.longitude()));
        return Map.of("status", "OK", "message", "Météo actualisée : " + city.name(),
                "acceptedAt", Instant.now().toString());
    }
}
