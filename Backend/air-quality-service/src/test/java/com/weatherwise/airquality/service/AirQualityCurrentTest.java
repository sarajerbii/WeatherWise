package com.weatherwise.airquality.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.airquality.client.CityClient;
import com.weatherwise.airquality.client.OpenMeteoClient;
import com.weatherwise.airquality.dto.CityDTO;
import com.weatherwise.airquality.entity.AirQualityObservation;
import com.weatherwise.airquality.exception.ResourceNotFoundException;
import com.weatherwise.airquality.producer.AirQualityEventPublisher;
import com.weatherwise.airquality.repository.AirQualityRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Première consultation d'une ville : la mesure est récupérée sans action de l'utilisateur. */
class AirQualityCurrentTest {

    private final AirQualityRepository repository = mock(AirQualityRepository.class);
    private final OpenMeteoClient openMeteo = mock(OpenMeteoClient.class);
    private final CityClient cities = mock(CityClient.class);
    private final AirQualityService service =
            new AirQualityService(repository, openMeteo, cities, mock(AirQualityEventPublisher.class));

    @Test
    void firstConsultationFetchesAndSavesTheMeasure() throws Exception {
        CityDTO paris = mock(CityDTO.class);
        when(paris.name()).thenReturn("Paris");
        when(paris.latitude()).thenReturn(48.85);
        when(paris.longitude()).thenReturn(2.35);
        when(cities.getCity(2L)).thenReturn(paris);
        when(repository.findFirstByCityIdOrderByObservedAtDesc(2L)).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(openMeteo.getCurrentAirQuality(48.85, 2.35)).thenReturn(
                new ObjectMapper().readTree("{\"time\":\"2026-12-27T17:00\",\"us_aqi\":42,\"pm2_5\":8.1}"));

        AirQualityObservation current = service.getCurrent(2L);

        assertThat(current.getCityName()).isEqualTo("Paris");
        assertThat(current.getAirQualityIndex().getAqiValue()).isEqualTo(42);
    }

    @Test
    void knownCityIsReadFromTheDatabase() {
        AirQualityObservation saved = new AirQualityObservation();
        when(repository.findFirstByCityIdOrderByObservedAtDesc(1L)).thenReturn(Optional.of(saved));

        assertThat(service.getCurrent(1L)).isSameAs(saved);
        verifyNoInteractions(openMeteo, cities);
    }

    @Test
    void unknownCityIsStillNotFound() {
        when(repository.findFirstByCityIdOrderByObservedAtDesc(99L)).thenReturn(Optional.empty());
        when(cities.getCity(99L)).thenThrow(new ResourceNotFoundException("Ville introuvable : 99"));

        assertThatThrownBy(() -> service.getCurrent(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
