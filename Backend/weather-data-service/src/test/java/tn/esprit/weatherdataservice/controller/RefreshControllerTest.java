package tn.esprit.weatherdataservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tn.esprit.weatherdataservice.client.CityClient;
import tn.esprit.weatherdataservice.client.CityDto;
import tn.esprit.weatherdataservice.dto.RefreshRequest;
import tn.esprit.weatherdataservice.event.FavoriteAddedEvent;
import tn.esprit.weatherdataservice.service.WeatherCacheService;

class RefreshControllerTest {

    @Test
    void utiliseLesCoordonneesDuServiceDesVilles() {
        CityClient cities = mock(CityClient.class);
        WeatherCacheService cache = mock(WeatherCacheService.class);
        when(cities.findById(4L)).thenReturn(new CityDto(4L, "Paris", "France", 48.85, 2.35, "Europe/Paris"));

        var body = new RefreshController(cities, cache).refresh(new RefreshRequest(4L));

        ArgumentCaptor<FavoriteAddedEvent> event = ArgumentCaptor.forClass(FavoriteAddedEvent.class);
        verify(cache).cacheWeatherForFavorite(event.capture());
        assertThat(event.getValue().cityId()).isEqualTo(4L);
        assertThat(event.getValue().latitude()).isEqualTo(48.85);
        assertThat(event.getValue().eventId()).isNotBlank();
        assertThat(body).containsEntry("status", "OK");
    }
}
