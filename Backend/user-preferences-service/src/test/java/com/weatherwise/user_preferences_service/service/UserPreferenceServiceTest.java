package com.weatherwise.user_preferences_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.weatherwise.user_preferences_service.dto.CityResponse;
import com.weatherwise.user_preferences_service.dto.FavoriteCityResponse;
import com.weatherwise.user_preferences_service.dto.PreferencesUpdatedEvent;
import com.weatherwise.user_preferences_service.dto.UserPreferenceRequest;
import com.weatherwise.user_preferences_service.dto.UserPreferenceResponse;
import com.weatherwise.user_preferences_service.entity.UserPreference;
import com.weatherwise.user_preferences_service.enums.Language;
import com.weatherwise.user_preferences_service.enums.NotificationChannel;
import com.weatherwise.user_preferences_service.enums.TemperatureUnit;
import com.weatherwise.user_preferences_service.enums.WindSpeedUnit;
import com.weatherwise.user_preferences_service.exception.CityNotInFavoritesException;
import com.weatherwise.user_preferences_service.exception.PreferenceNotFoundException;
import com.weatherwise.user_preferences_service.feignClient.CityFavoritesClient;
import com.weatherwise.user_preferences_service.producer.PreferencesProducer;
import com.weatherwise.user_preferences_service.repository.UserPreferenceRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserPreferenceServiceTest {

    private static final String USER_ID = "user-1";

    @Mock
    private UserPreferenceRepository repository;

    @Mock
    private CityFavoritesClient cityFavoritesClient;

    @Mock
    private PreferencesProducer preferencesProducer;

    @InjectMocks
    private UserPreferenceService service;

    // ------------------------------------------------------------------ CRUD

    @Test
    void getOrCreate_whenAbsent_createsDefaultProfile() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));

        UserPreferenceResponse result = service.getOrCreate(USER_ID);

        assertThat(result.userId()).isEqualTo(USER_ID);
        assertThat(result.temperatureUnit()).isEqualTo(TemperatureUnit.CELSIUS);
        assertThat(result.windSpeedUnit()).isEqualTo(WindSpeedUnit.KM_H);
        assertThat(result.language()).isEqualTo(Language.FR);
        assertThat(result.notificationChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(result.notificationsEnabled()).isTrue();
        assertThat(result.defaultCityId()).isNull();
        verify(repository).save(any(UserPreference.class));
    }

    @Test
    void getOrCreate_whenExists_returnsItWithoutSaving() {
        UserPreference existing = UserPreference.defaultsFor(USER_ID);
        existing.setLanguage(Language.EN);
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));

        UserPreferenceResponse result = service.getOrCreate(USER_ID);

        assertThat(result.language()).isEqualTo(Language.EN);
        verify(repository, never()).save(any(UserPreference.class));
    }

    @Test
    void getByUserId_whenAbsent_throwsNotFound() {
        when(repository.findByUserId("ghost")).thenReturn(Optional.empty());

        assertThrows(PreferenceNotFoundException.class, () -> service.getByUserId("ghost"));
    }

    @Test
    void getByUserId_whenExists_returnsProfile() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(UserPreference.defaultsFor(USER_ID)));

        UserPreferenceResponse result = service.getByUserId(USER_ID);

        assertThat(result.userId()).isEqualTo(USER_ID);
    }

    @Test
    void replace_updatesAllFields() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(UserPreference.defaultsFor(USER_ID)));
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));
        UserPreferenceRequest request = new UserPreferenceRequest(
                TemperatureUnit.FAHRENHEIT, WindSpeedUnit.MPH, Language.AR, NotificationChannel.EMAIL, false);

        UserPreferenceResponse result = service.replace(USER_ID, request);

        assertThat(result.temperatureUnit()).isEqualTo(TemperatureUnit.FAHRENHEIT);
        assertThat(result.windSpeedUnit()).isEqualTo(WindSpeedUnit.MPH);
        assertThat(result.language()).isEqualTo(Language.AR);
        assertThat(result.notificationsEnabled()).isFalse();
    }

    @Test
    void replace_whenAbsent_createsThenReplaces() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));
        UserPreferenceRequest request = new UserPreferenceRequest(
                TemperatureUnit.FAHRENHEIT, WindSpeedUnit.M_S, Language.EN, NotificationChannel.EMAIL, true);

        UserPreferenceResponse result = service.replace(USER_ID, request);

        assertThat(result.userId()).isEqualTo(USER_ID);
        assertThat(result.temperatureUnit()).isEqualTo(TemperatureUnit.FAHRENHEIT);
        assertThat(result.windSpeedUnit()).isEqualTo(WindSpeedUnit.M_S);
        assertThat(result.language()).isEqualTo(Language.EN);
    }

    @Test
    void updateNotifications_changesOnlyTheNotificationFlag() {
        UserPreference existing = UserPreference.defaultsFor(USER_ID);
        existing.setLanguage(Language.EN);
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));

        UserPreferenceResponse result = service.updateNotifications(USER_ID, false);

        assertThat(result.notificationsEnabled()).isFalse();
        assertThat(result.language()).isEqualTo(Language.EN);
    }

    @Test
    void reset_whenExists_deletesProfile() {
        UserPreference existing = UserPreference.defaultsFor(USER_ID);
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));

        service.reset(USER_ID);

        verify(repository).delete(existing);
    }

    @Test
    void reset_whenAbsent_doesNothing() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        service.reset(USER_ID);

        verify(repository, never()).delete(any(UserPreference.class));
    }

    // ------------------------------------------------------------------ asynchrone : producteur preferences.updated

    @Test
    void replace_publishesPreferencesUpdatedEvent() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(UserPreference.defaultsFor(USER_ID)));
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));
        UserPreferenceRequest request = new UserPreferenceRequest(
                TemperatureUnit.FAHRENHEIT, WindSpeedUnit.MPH, Language.EN, NotificationChannel.EMAIL, false);

        service.replace(USER_ID, request);

        ArgumentCaptor<PreferencesUpdatedEvent> captor = ArgumentCaptor.forClass(PreferencesUpdatedEvent.class);
        verify(preferencesProducer).envoyerPreferencesModifiees(captor.capture());
        PreferencesUpdatedEvent event = captor.getValue();
        assertThat(event.userId()).isEqualTo(USER_ID);
        assertThat(event.temperatureUnit()).isEqualTo(TemperatureUnit.FAHRENHEIT);
        assertThat(event.windSpeedUnit()).isEqualTo(WindSpeedUnit.MPH);
        assertThat(event.language()).isEqualTo(Language.EN);
        assertThat(event.notificationsEnabled()).isFalse();
    }

    @Test
    void updateNotifications_publishesPreferencesUpdatedEvent() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(UserPreference.defaultsFor(USER_ID)));
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));

        service.updateNotifications(USER_ID, false);

        ArgumentCaptor<PreferencesUpdatedEvent> captor = ArgumentCaptor.forClass(PreferencesUpdatedEvent.class);
        verify(preferencesProducer).envoyerPreferencesModifiees(captor.capture());
        assertThat(captor.getValue().userId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().notificationsEnabled()).isFalse();
    }

    @Test
    void getOrCreate_doesNotPublishAnyEvent() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(UserPreference.defaultsFor(USER_ID)));

        service.getOrCreate(USER_ID);

        verify(preferencesProducer, never()).envoyerPreferencesModifiees(any(PreferencesUpdatedEvent.class));
    }

    // ------------------------------------------------------------------ synchrone : Feign vers City & Favorites

    @Test
    void updateDefaultCity_whenCityIsAFavorite_savesIt() {
        when(cityFavoritesClient.getMyFavorites())
                .thenReturn(List.of(new FavoriteCityResponse(1L, "Maison", new CityResponse(5L, "Tunis", "TN"))));
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(UserPreference.defaultsFor(USER_ID)));
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));

        UserPreferenceResponse result = service.updateDefaultCity(USER_ID, 5L);

        assertThat(result.defaultCityId()).isEqualTo(5L);
    }

    @Test
    void updateDefaultCity_whenCityIsNotAFavorite_throwsConflictAndSavesNothing() {
        when(cityFavoritesClient.getMyFavorites())
                .thenReturn(List.of(new FavoriteCityResponse(1L, "Bureau", new CityResponse(7L, "Sfax", "TN"))));

        assertThrows(CityNotInFavoritesException.class, () -> service.updateDefaultCity(USER_ID, 5L));

        verify(repository, never()).save(any(UserPreference.class));
    }

    @Test
    void updateDefaultCity_whenNoFavoriteAtAll_throwsConflict() {
        when(cityFavoritesClient.getMyFavorites()).thenReturn(List.of());

        assertThrows(CityNotInFavoritesException.class, () -> service.updateDefaultCity(USER_ID, 5L));
    }

    // ------------------------------------------------------------------ asynchrone : consommateur favorite.added

    @Test
    void applyFavoriteAdded_whenNoDefaultCity_setsIt() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(UserPreference.defaultsFor(USER_ID)));
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));

        service.applyFavoriteAdded(USER_ID, 5L);

        ArgumentCaptor<UserPreference> captor = ArgumentCaptor.forClass(UserPreference.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getDefaultCityId()).isEqualTo(5L);
    }

    @Test
    void applyFavoriteAdded_whenDefaultCityAlreadySet_keepsIt() {
        UserPreference existing = UserPreference.defaultsFor(USER_ID);
        existing.setDefaultCityId(3L);
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));

        service.applyFavoriteAdded(USER_ID, 5L);

        assertThat(existing.getDefaultCityId()).isEqualTo(3L);
        verify(repository, never()).save(any(UserPreference.class));
    }

    @Test
    void applyFavoriteAdded_whenNoProfileYet_createsItWithTheCity() {
        when(repository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(repository.save(any(UserPreference.class))).thenAnswer(inv -> inv.getArgument(0));

        service.applyFavoriteAdded(USER_ID, 5L);

        ArgumentCaptor<UserPreference> captor = ArgumentCaptor.forClass(UserPreference.class);
        verify(repository, times(2)).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getDefaultCityId()).isEqualTo(5L);
    }
}
