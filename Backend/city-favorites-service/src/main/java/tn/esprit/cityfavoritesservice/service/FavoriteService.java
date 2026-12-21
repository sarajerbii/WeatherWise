package tn.esprit.cityfavoritesservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfavoritesservice.client.WeatherDataClient;
import tn.esprit.cityfavoritesservice.dto.FavoriteAliasRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteResponse;
import tn.esprit.cityfavoritesservice.dto.FavoriteWeatherResponse;
import tn.esprit.cityfavoritesservice.dto.WeatherObservationDTO;
import tn.esprit.cityfavoritesservice.entity.City;
import tn.esprit.cityfavoritesservice.entity.CityAlertStatus;
import tn.esprit.cityfavoritesservice.entity.FavoriteCity;
import tn.esprit.cityfavoritesservice.event.FavoriteAddedEvent;
import tn.esprit.cityfavoritesservice.exception.ConflictException;
import tn.esprit.cityfavoritesservice.exception.NotFoundException;
import tn.esprit.cityfavoritesservice.repository.CityRepository;
import tn.esprit.cityfavoritesservice.repository.FavoriteCityRepository;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class FavoriteService {

    private static final Logger log = LoggerFactory.getLogger(FavoriteService.class);

    private final FavoriteCityRepository favoriteRepository;
    private final CityRepository cityRepository;
    private final CityAlertStatusService alertStatusService;
    private final ApplicationEventPublisher eventPublisher;
    private final WeatherDataClient weatherDataClient;

    public FavoriteService(FavoriteCityRepository favoriteRepository,
                           CityRepository cityRepository,
                           CityAlertStatusService alertStatusService,
                           ApplicationEventPublisher eventPublisher,
                           WeatherDataClient weatherDataClient) {
        this.favoriteRepository = favoriteRepository;
        this.cityRepository = cityRepository;
        this.alertStatusService = alertStatusService;
        this.eventPublisher = eventPublisher;
        this.weatherDataClient = weatherDataClient;
    }

    public List<FavoriteResponse> list(String userId) {
        List<FavoriteCity> favorites = favoriteRepository.findByUserIdOrderByAddedAtDesc(userId);
        // une seule requete pour toutes les alertes actives des villes en favori
        Map<Long, CityAlertStatus> alerts = alertStatusService.findActiveByCityIds(
                favorites.stream().map(f -> f.getCity().getId()).toList());
        return favorites.stream()
                .map(f -> FavoriteResponse.from(f, alerts.get(f.getCity().getId())))
                .toList();
    }

    /**
     * Favoris + dernière météo connue de chaque ville (appel synchrone à
     * Weather-Data-Service). Une ville sans donnée ou un service indisponible
     * renvoie {@code weather = null} sans faire échouer la requête.
     */
    public List<FavoriteWeatherResponse> listWithWeather(String userId) {
        return list(userId).stream()
                .map(f -> new FavoriteWeatherResponse(f, latestWeather(f.city().id())))
                .toList();
    }

    private WeatherObservationDTO latestWeather(Long cityId) {
        try {
            return weatherDataClient.latestObservation(cityId);
        } catch (Exception ex) {
            log.warn("Météo indisponible pour cityId={} : {}", cityId, ex.getMessage());
            return null;
        }
    }

    @Transactional
    public FavoriteResponse add(String userId, FavoriteRequest req) {
        City city = cityRepository.findById(req.cityId())
                .orElseThrow(() -> new NotFoundException("Ville introuvable : " + req.cityId()));
        if (favoriteRepository.existsByUserIdAndCityId(userId, city.getId())) {
            throw new ConflictException("Cette ville est déjà dans vos favoris.");
        }
        FavoriteCity saved = favoriteRepository.saveAndFlush(new FavoriteCity(userId, city, req.alias()));
        eventPublisher.publishEvent(new FavoriteAddedEvent(
                UUID.randomUUID().toString(),
                userId,
                city.getId(),
                city.getName(),
                city.getLatitude(),
                city.getLongitude()
        ));
        return FavoriteResponse.from(saved, alertStatusService.findActiveForCity(city.getId()));
    }

    @Transactional
    public FavoriteResponse updateAlias(String userId, Long favoriteId, FavoriteAliasRequest req) {
        FavoriteCity favorite = getOwnedOrThrow(userId, favoriteId);
        favorite.setAlias(req.alias());
        FavoriteCity saved = favoriteRepository.saveAndFlush(favorite);
        return FavoriteResponse.from(saved, alertStatusService.findActiveForCity(saved.getCity().getId()));
    }

    @Transactional
    public void remove(String userId, Long favoriteId) {
        favoriteRepository.delete(getOwnedOrThrow(userId, favoriteId));
    }

    /** Un utilisateur ne peut accéder qu'à ses propres favoris : sinon 404. */
    private FavoriteCity getOwnedOrThrow(String userId, Long favoriteId) {
        return favoriteRepository.findByIdAndUserId(favoriteId, userId)
                .orElseThrow(() -> new NotFoundException("Favori introuvable : " + favoriteId));
    }
}
