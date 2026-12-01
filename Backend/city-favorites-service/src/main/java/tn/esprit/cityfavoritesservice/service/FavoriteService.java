package tn.esprit.cityfavoritesservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfavoritesservice.dto.FavoriteAliasRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteResponse;
import tn.esprit.cityfavoritesservice.entity.City;
import tn.esprit.cityfavoritesservice.entity.FavoriteCity;
import tn.esprit.cityfavoritesservice.exception.ConflictException;
import tn.esprit.cityfavoritesservice.exception.NotFoundException;
import tn.esprit.cityfavoritesservice.repository.CityRepository;
import tn.esprit.cityfavoritesservice.repository.FavoriteCityRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FavoriteService {

    private final FavoriteCityRepository favoriteRepository;
    private final CityRepository cityRepository;

    public FavoriteService(FavoriteCityRepository favoriteRepository, CityRepository cityRepository) {
        this.favoriteRepository = favoriteRepository;
        this.cityRepository = cityRepository;
    }

    public List<FavoriteResponse> list(String userId) {
        return favoriteRepository.findByUserIdOrderByAddedAtDesc(userId)
                .stream().map(FavoriteResponse::from).toList();
    }

    @Transactional
    public FavoriteResponse add(String userId, FavoriteRequest req) {
        City city = cityRepository.findById(req.cityId())
                .orElseThrow(() -> new NotFoundException("Ville introuvable : " + req.cityId()));
        if (favoriteRepository.existsByUserIdAndCityId(userId, city.getId())) {
            throw new ConflictException("Cette ville est déjà dans vos favoris.");
        }
        FavoriteCity saved = favoriteRepository.saveAndFlush(new FavoriteCity(userId, city, req.alias()));
        return FavoriteResponse.from(saved);
    }

    @Transactional
    public FavoriteResponse updateAlias(String userId, Long favoriteId, FavoriteAliasRequest req) {
        FavoriteCity favorite = getOwnedOrThrow(userId, favoriteId);
        favorite.setAlias(req.alias());
        return FavoriteResponse.from(favoriteRepository.saveAndFlush(favorite));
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
