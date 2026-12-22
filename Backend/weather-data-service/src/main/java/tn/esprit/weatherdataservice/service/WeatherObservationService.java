package tn.esprit.weatherdataservice.service;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import tn.esprit.weatherdataservice.client.CityClient;
import tn.esprit.weatherdataservice.client.CityDto;
import tn.esprit.weatherdataservice.dto.ObservationDetails;
import tn.esprit.weatherdataservice.dto.WeatherObservationRequest;
import tn.esprit.weatherdataservice.dto.WeatherObservationResponse;
import tn.esprit.weatherdataservice.exception.ConflictException;
import tn.esprit.weatherdataservice.exception.ResourceNotFoundException;
import tn.esprit.weatherdataservice.model.WeatherObservation;
import tn.esprit.weatherdataservice.producer.WeatherUpdatedProducer;
import tn.esprit.weatherdataservice.repository.WeatherObservationRepository;

@Service
public class WeatherObservationService {
    private final WeatherObservationRepository repo;
    private final WeatherUpdatedProducer weatherUpdatedProducer;
    private final CityClient cityClient;
    private final boolean cityValidationEnabled;

    public WeatherObservationService(WeatherObservationRepository repo,
                                     WeatherUpdatedProducer weatherUpdatedProducer,
                                     CityClient cityClient,
                                     @Value("${weatherwise.city-validation.enabled:true}") boolean cityValidationEnabled) {
        this.repo = repo;
        this.weatherUpdatedProducer = weatherUpdatedProducer;
        this.cityClient = cityClient;
        this.cityValidationEnabled = cityValidationEnabled;
    }

    public WeatherObservation create(WeatherObservationRequest r) {
        // Règle 1 : la ville doit exister chez City-Favorites (sinon FeignException.NotFound -> 404)
        if (cityValidationEnabled) {
            cityClient.findById(r.cityId());
        }
        // Règle 2 : une seule observation par (ville, date) -> 409
        if (repo.existsByCityIdAndObservedAt(r.cityId(), r.observedAt())) {
            throw new ConflictException("Une observation existe déjà pour la ville " + r.cityId()
                    + " à " + r.observedAt());
        }
        // Règle 3 : observedAt pas dans le futur -> 400 (@PastOrPresent sur le DTO)
        WeatherObservation saved = repo.save(toDoc(null, r));
        weatherUpdatedProducer.publishObservation(saved);
        return saved;
    }

    public WeatherObservation get(String id) {
        return repo.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Observation " + id + " introuvable"));
    }

    /** Endpoint fournisseur pour les autres services (Aziz, Trip-Planner). */
    public WeatherObservation latest(Long cityId) {
        return repo.findFirstByCityIdOrderByObservedAtDesc(cityId).orElseThrow(
                () -> new ResourceNotFoundException("Aucune observation pour la ville " + cityId));
    }

    /** Observation enrichie avec la ville : un appel MongoDB + un appel Feign. */
    public ObservationDetails details(String id) {
        WeatherObservation obs = get(id);
        CityDto city = cityClient.findById(obs.cityId());
        return new ObservationDetails(WeatherObservationResponse.from(obs), city);
    }

    public Page<WeatherObservation> search(Long cityId, Instant from, Instant to, Pageable p) {
        if (from != null && to != null)
            return repo.findByCityIdAndObservedAtBetweenOrderByObservedAtDesc(cityId, from, to, p);
        return repo.findByCityIdOrderByObservedAtDesc(cityId, p);
    }

    public WeatherObservation update(String id, WeatherObservationRequest r) {
        get(id);
        return repo.save(toDoc(id, r));
    }

    public void delete(String id) { get(id); repo.deleteById(id); }

    private WeatherObservation toDoc(String id, WeatherObservationRequest r) {
        return new WeatherObservation(id, r.cityId(), r.observedAt(), r.temperature(), r.humidity(),
                r.pressure(), r.windSpeed(), r.windDirection(), r.description());
    }
}