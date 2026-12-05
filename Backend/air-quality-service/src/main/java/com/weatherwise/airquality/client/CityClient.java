package com.weatherwise.airquality.client;

import com.weatherwise.airquality.dto.CityDTO;
import com.weatherwise.airquality.exception.ExternalApiException;
import com.weatherwise.airquality.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

// CLIENT SYNCHRONE : j'appelle le City & Favorites-Service et j'attends sa réponse
@Component
public class CityClient {
    @Value("${city-service.url:http://city-favorites-service}") String cityServiceUrl;
    private final RestTemplate restTemplate;

    public CityClient(RestTemplate restTemplate,
                      @Value("${city-service.url}") String cityServiceUrl) {
        this.restTemplate = restTemplate;
        this.cityServiceUrl = cityServiceUrl;
    }

    public CityDTO getCity(Long cityId) {
        try {
            CityDTO city = restTemplate.getForObject(
                    cityServiceUrl + "/api/cities/" + cityId, CityDTO.class);

            if (city == null || city.latitude() == null || city.longitude() == null) {
                throw new ResourceNotFoundException("Coordonnées introuvables pour la ville " + cityId);
            }
            return city;

        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Ville introuvable : " + cityId);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalApiException("City-Service indisponible : " + e.getMessage());
        }
    }
}
