package tn.esprit.weatherdataservice.dto;

import tn.esprit.weatherdataservice.client.CityDto;

public record ObservationDetails(WeatherObservationResponse observation, CityDto city) {}