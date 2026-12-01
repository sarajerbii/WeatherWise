package tn.esprit.cityfavoritesservice.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfavoritesservice.dto.CityRequest;
import tn.esprit.cityfavoritesservice.dto.CityResponse;
import tn.esprit.cityfavoritesservice.entity.City;
import tn.esprit.cityfavoritesservice.exception.ConflictException;
import tn.esprit.cityfavoritesservice.exception.NotFoundException;
import tn.esprit.cityfavoritesservice.repository.CityRepository;
import tn.esprit.cityfavoritesservice.repository.FavoriteCityRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CityService {

    /** Rayon de recherche autour d'un point (en degrés, environ 55 km). */
    private static final double SEARCH_DELTA_DEGREES = 0.5;

    private final CityRepository cityRepository;
    private final FavoriteCityRepository favoriteRepository;

    public CityService(CityRepository cityRepository, FavoriteCityRepository favoriteRepository) {
        this.cityRepository = cityRepository;
        this.favoriteRepository = favoriteRepository;
    }

    public List<CityResponse> findAll() {
        return cityRepository.findAll().stream().map(CityResponse::from).toList();
    }

    public CityResponse findById(Long id) {
        return CityResponse.from(getOrThrow(id));
    }

    public List<CityResponse> searchByName(String name) {
        return cityRepository.findByNameContainingIgnoreCaseOrderByNameAsc(name.trim())
                .stream().map(CityResponse::from).toList();
    }

    public CityResponse searchByCoordinates(double lat, double lon) {
        return cityRepository.findNearest(lat, lon, SEARCH_DELTA_DEGREES, PageRequest.of(0, 1))
                .stream().findFirst()
                .map(CityResponse::from)
                .orElseThrow(() -> new NotFoundException("Aucune ville trouvée près de ces coordonnées."));
    }

    @Transactional
    public CityResponse create(CityRequest req) {
        if (cityRepository.existsByNameIgnoreCaseAndCountryIgnoreCase(req.name(), req.country())) {
            throw new ConflictException("Cette ville existe déjà.");
        }
        City city = new City();
        apply(city, req);
        return CityResponse.from(cityRepository.saveAndFlush(city));
    }

    @Transactional
    public CityResponse update(Long id, CityRequest req) {
        City city = getOrThrow(id);
        apply(city, req);
        return CityResponse.from(cityRepository.saveAndFlush(city));
    }

    @Transactional
    public void delete(Long id) {
        City city = getOrThrow(id);
        if (favoriteRepository.existsByCityId(id)) {
            throw new ConflictException("Impossible de supprimer : cette ville est utilisée dans des favoris.");
        }
        cityRepository.delete(city);
    }

    private City getOrThrow(Long id) {
        return cityRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ville introuvable : " + id));
    }

    private void apply(City city, CityRequest req) {
        city.setName(req.name().trim());
        city.setCountry(req.country().trim());
        city.setLatitude(req.latitude());
        city.setLongitude(req.longitude());
        city.setTimezone(req.timezone());
    }
}
