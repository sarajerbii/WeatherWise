package com.weatherwise.user_preferences_service.feignClient;

import com.weatherwise.user_preferences_service.dto.FavoriteCityResponse;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;


@FeignClient(name = "city-favorites-service")
public interface CityFavoritesClient {


    @GetMapping("/api/cities/favorites")
    List<FavoriteCityResponse> getMyFavorites();
}
