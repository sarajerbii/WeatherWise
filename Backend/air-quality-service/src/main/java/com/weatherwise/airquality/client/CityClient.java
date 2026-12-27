package com.weatherwise.airquality.client;

import com.weatherwise.airquality.dto.CityDTO;
import com.weatherwise.airquality.exception.ExternalApiException;
import com.weatherwise.airquality.exception.ResourceNotFoundException;
import feign.FeignException;
import org.springframework.stereotype.Component;

// CLIENT SYNCHRONE : j'appelle le City & Favorites-Service avec OpenFeign
// et je traduis les erreurs en exceptions de mon service
@Component
public class CityClient {

    private final CityFeignClient cityFeignClient;

    public CityClient(CityFeignClient cityFeignClient) {
        this.cityFeignClient = cityFeignClient;
    }

    public CityDTO getCity(Long cityId) {
        try {
            CityDTO city = cityFeignClient.getCityById(cityId);

            if (city == null || city.latitude() == null || city.longitude() == null) {
                throw new ResourceNotFoundException("Coordonnées introuvables pour la ville " + cityId);
            }
            return city;

        } catch (FeignException.NotFound e) {
            // le City-Service a répondu 404
            throw new ResourceNotFoundException("Ville introuvable : " + cityId);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            // service arrêté, absent d'Eureka, délai dépassé...
            throw new ExternalApiException("City-Service indisponible : " + e.getMessage());
        }
    }
}