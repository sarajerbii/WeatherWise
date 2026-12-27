package tn.esprit.cityfavoritesservice.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.ApplicationEventPublisher;
import tn.esprit.cityfavoritesservice.client.WeatherDataClient;
import tn.esprit.cityfavoritesservice.dto.FavoriteRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteResponse;
import tn.esprit.cityfavoritesservice.entity.City;
import tn.esprit.cityfavoritesservice.entity.FavoriteCity;
import tn.esprit.cityfavoritesservice.exception.ConflictException;
import tn.esprit.cityfavoritesservice.repository.CityRepository;
import tn.esprit.cityfavoritesservice.repository.FavoriteCityRepository;
import tn.esprit.cityfavoritesservice.service.CityAlertStatusService;
import tn.esprit.cityfavoritesservice.service.FavoriteService;

import java.net.ConnectException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteAddedEventPublishingTest {

    @Mock
    private FavoriteCityRepository favoriteRepository;

    @Mock
    private CityRepository cityRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private CityAlertStatusService alertStatusService;

    @Mock
    private WeatherDataClient weatherDataClient;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void addFavoritePublishesFavoriteAddedEvent() {
        FavoriteService service = new FavoriteService(
                favoriteRepository, cityRepository, alertStatusService, eventPublisher, weatherDataClient);
        City paris = new City("Paris", "France", 48.85, 2.35, "Europe/Paris");
        // Set id via reflection since JPA generates it
        org.springframework.test.util.ReflectionTestUtils.setField(paris, "id", 4L);

        when(cityRepository.findById(4L)).thenReturn(Optional.of(paris));
        when(favoriteRepository.existsByUserIdAndCityId("user-sub-1", 4L)).thenReturn(false);
        when(favoriteRepository.saveAndFlush(any(FavoriteCity.class))).thenAnswer(inv -> {
            FavoriteCity fc = inv.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(fc, "id", 10L);
            return fc;
        });

        FavoriteResponse response = service.add("user-sub-1", new FavoriteRequest(4L, "Travail"));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.city().name()).isEqualTo("Paris");

        ArgumentCaptor<FavoriteAddedEvent> captor = ArgumentCaptor.forClass(FavoriteAddedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());

        FavoriteAddedEvent published = captor.getValue();
        assertThat(published.eventId()).isNotBlank();
        assertThat(published.userId()).isEqualTo("user-sub-1");
        assertThat(published.cityId()).isEqualTo(4L);
        assertThat(published.name()).isEqualTo("Paris");
        assertThat(published.latitude()).isEqualTo(48.85);
        assertThat(published.longitude()).isEqualTo(2.35);
    }

    @Test
    void duplicateFavoriteDoesNotPublishEvent() {
        FavoriteService service = new FavoriteService(
                favoriteRepository, cityRepository, alertStatusService, eventPublisher, weatherDataClient);
        City paris = new City("Paris", "France", 48.85, 2.35, "Europe/Paris");
        org.springframework.test.util.ReflectionTestUtils.setField(paris, "id", 4L);

        when(cityRepository.findById(4L)).thenReturn(Optional.of(paris));
        when(favoriteRepository.existsByUserIdAndCityId("user-sub-1", 4L)).thenReturn(true);

        assertThatThrownBy(() -> service.add("user-sub-1", new FavoriteRequest(4L, null)))
                .isInstanceOf(ConflictException.class);
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void publisherSendsToTopicExchangeAndNeverThrowsIfRabbitDown() {
        FavoriteEventPublisher publisher = new FavoriteEventPublisher(
                rabbitTemplate, "weatherwise.events", "favorite.added");
        FavoriteAddedEvent event = new FavoriteAddedEvent("evt-123", "user-sub-1", 4L, "Paris", 48.85, 2.35);

        publisher.onFavoriteAdded(event);
        verify(rabbitTemplate).convertAndSend("weatherwise.events", "favorite.added", event);

        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).convertAndSend("weatherwise.events", "favorite.added", event);

        assertThatCode(() -> publisher.onFavoriteAdded(event)).doesNotThrowAnyException();
    }
}
