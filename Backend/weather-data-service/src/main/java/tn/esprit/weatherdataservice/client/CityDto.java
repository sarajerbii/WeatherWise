package tn.esprit.weatherdataservice.client;

public record CityDto(Long id, String name, String country,
                      Double latitude, Double longitude, String timezone) {}