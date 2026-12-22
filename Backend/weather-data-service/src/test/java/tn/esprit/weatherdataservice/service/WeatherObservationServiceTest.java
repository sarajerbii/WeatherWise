package tn.esprit.weatherdataservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import feign.FeignException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.weatherdataservice.client.CityClient;
import tn.esprit.weatherdataservice.client.CityDto;
import tn.esprit.weatherdataservice.dto.WeatherObservationRequest;
import tn.esprit.weatherdataservice.exception.ConflictException;
import tn.esprit.weatherdataservice.exception.ResourceNotFoundException;
import tn.esprit.weatherdataservice.model.WeatherObservation;
import tn.esprit.weatherdataservice.producer.WeatherUpdatedProducer;
import tn.esprit.weatherdataservice.repository.WeatherObservationRepository;

class WeatherObservationServiceTest {

    private WeatherObservationRepository repo;
    private WeatherUpdatedProducer producer;
    private CityClient cityClient;
    private WeatherObservationService service;

    private final Instant t = Instant.parse("2026-12-21T20:00:00Z");
    private final WeatherObservationRequest req =
            new WeatherObservationRequest(1L, t, 20.0, 50.0, 1015.0, 10.0, 180.0, "test");

    @BeforeEach
    void setUp() {
        repo = mock(WeatherObservationRepository.class);
        producer = mock(WeatherUpdatedProducer.class);
        cityClient = mock(CityClient.class);
        service = new WeatherObservationService(repo, producer, cityClient, true);
    }

    @Test
    void create_ok() {
        when(cityClient.findById(1L)).thenReturn(new CityDto(1L, "Tunis", "TN", 36.8, 10.18, "Africa/Tunis"));
        when(repo.existsByCityIdAndObservedAt(1L, t)).thenReturn(false);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThat(service.create(req).cityId()).isEqualTo(1L);
        verify(producer).publishObservation(any());
    }

    @Test
    void create_409_siDoublon() {
        when(repo.existsByCityIdAndObservedAt(1L, t)).thenReturn(true);

        assertThatThrownBy(() -> service.create(req)).isInstanceOf(ConflictException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void create_propageNotFoundFeign_siVilleInconnue() {
        when(cityClient.findById(1L)).thenThrow(mock(FeignException.NotFound.class));

        assertThatThrownBy(() -> service.create(req)).isInstanceOf(FeignException.NotFound.class);
        verify(repo, never()).save(any());
    }

    @Test
    void create_sansValidationDeVille() {
        service = new WeatherObservationService(repo, producer, cityClient, false);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        service.create(req);
        verify(cityClient, never()).findById(any());
    }

    @Test
    void latest_404_siAucuneObservation() {
        when(repo.findFirstByCityIdOrderByObservedAtDesc(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.latest(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void details_enrichitAvecLaVille() {
        WeatherObservation obs = new WeatherObservation("o1", 1L, t, 20.0, 50.0, 1015.0, 10.0, 180.0, "x");
        when(repo.findById("o1")).thenReturn(Optional.of(obs));
        when(cityClient.findById(1L)).thenReturn(new CityDto(1L, "Tunis", "TN", 36.8, 10.18, "Africa/Tunis"));

        assertThat(service.details("o1").city().name()).isEqualTo("Tunis");
    }
}