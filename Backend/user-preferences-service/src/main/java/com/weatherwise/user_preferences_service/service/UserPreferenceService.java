package com.weatherwise.user_preferences_service.service;

import com.weatherwise.user_preferences_service.dto.FavoriteCityResponse;
import com.weatherwise.user_preferences_service.dto.PreferencesUpdatedEvent;
import com.weatherwise.user_preferences_service.dto.UserPreferenceRequest;
import com.weatherwise.user_preferences_service.dto.UserPreferenceResponse;
import com.weatherwise.user_preferences_service.entity.UserPreference;
import com.weatherwise.user_preferences_service.exception.CityNotInFavoritesException;
import com.weatherwise.user_preferences_service.exception.PreferenceNotFoundException;
import com.weatherwise.user_preferences_service.feignClient.CityFavoritesClient;
import com.weatherwise.user_preferences_service.producer.PreferencesProducer;
import com.weatherwise.user_preferences_service.repository.UserPreferenceRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logique métier des préférences : CRUD + communications avec les autres microservices
 * (Feign vers City & Favorites, RabbitMQ vers Weather-Alert).
 * Chaque méthode reçoit l'identifiant Keycloak de l'utilisateur ({@code userId}).
 */
@Service
@Transactional
public class UserPreferenceService {

    private final UserPreferenceRepository repository;
    private final CityFavoritesClient cityFavoritesClient;
    private final PreferencesProducer preferencesProducer;

    public UserPreferenceService(UserPreferenceRepository repository,
                                 CityFavoritesClient cityFavoritesClient,
                                 PreferencesProducer preferencesProducer) {
        this.repository = repository;
        this.cityFavoritesClient = cityFavoritesClient;
        this.preferencesProducer = preferencesProducer;
    }

    /** READ (moi) : retourne le profil, créé avec les valeurs par défaut s'il n'existe pas encore. */
    public UserPreferenceResponse getOrCreate(String userId) {
        return UserPreferenceResponse.from(findOrCreate(userId));
    }

    /** READ (inter-services) : retourne le profil d'un utilisateur, 404 s'il n'existe pas. */
    @Transactional(readOnly = true)
    public UserPreferenceResponse getByUserId(String userId) {
        UserPreference preference = repository.findByUserId(userId)
                .orElseThrow(() -> new PreferenceNotFoundException(userId));
        return UserPreferenceResponse.from(preference);
    }

    /**
     * UPDATE (PUT) : remplace toutes les préférences ; crée le profil s'il n'existe pas.
     * Asynchrone : publie « preferences.updated » (consommé par Weather-Alert-Service).
     */
    public UserPreferenceResponse replace(String userId, UserPreferenceRequest request) {
        UserPreference preference = findOrCreate(userId);
        preference.setTemperatureUnit(request.temperatureUnit());
        preference.setWindSpeedUnit(request.windSpeedUnit());
        preference.setLanguage(request.language());
        preference.setNotificationChannel(request.notificationChannel());
        preference.setNotificationsEnabled(request.notificationsEnabled());
        UserPreference saved = repository.save(preference);
        preferencesProducer.envoyerPreferencesModifiees(PreferencesUpdatedEvent.from(saved));
        return UserPreferenceResponse.from(saved);
    }

    /**
     * UPDATE (PATCH) : active ou coupe uniquement les notifications.
     * Asynchrone : publie « preferences.updated ».
     */
    public UserPreferenceResponse updateNotifications(String userId, boolean enabled) {
        UserPreference preference = findOrCreate(userId);
        preference.setNotificationsEnabled(enabled);
        UserPreference saved = repository.save(preference);
        preferencesProducer.envoyerPreferencesModifiees(PreferencesUpdatedEvent.from(saved));
        return UserPreferenceResponse.from(saved);
    }

    /**
     * UPDATE (PATCH) : choisit la ville par défaut.
     * Synchrone : interroge City & Favorites (Feign) pour vérifier que la ville fait partie
     * des villes favorites de l'utilisateur avant d'enregistrer le choix (sinon 409).
     */
    public UserPreferenceResponse updateDefaultCity(String userId, Long cityId) {
        List<FavoriteCityResponse> favorites = cityFavoritesClient.getMyFavorites();
        boolean isFavorite = favorites.stream().anyMatch(favorite -> favorite.refersTo(cityId));
        if (!isFavorite) {
            throw new CityNotInFavoritesException(cityId);
        }

        UserPreference preference = findOrCreate(userId);
        preference.setDefaultCityId(cityId);
        return UserPreferenceResponse.from(repository.save(preference));
    }

    /**
     * Asynchrone : réaction à « favorite.added » (City & Favorites).
     * La ville devient la ville par défaut seulement si l'utilisateur n'en a pas encore.
     */
    public void applyFavoriteAdded(String userId, Long cityId) {
        UserPreference preference = findOrCreate(userId);
        if (preference.getDefaultCityId() == null) {
            preference.setDefaultCityId(cityId);
            repository.save(preference);
        }
    }

    /**
     * DELETE : réinitialise le profil en le supprimant. Le prochain GET /me recréera
     * un profil par défaut. Sans effet (et sans erreur) si le profil n'existe pas.
     */
    public void reset(String userId) {
        repository.findByUserId(userId).ifPresent(repository::delete);
    }

    private UserPreference findOrCreate(String userId) {
        return repository.findByUserId(userId)
                .orElseGet(() -> repository.save(UserPreference.defaultsFor(userId)));
    }
}
