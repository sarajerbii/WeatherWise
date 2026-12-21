package tn.esprit.weatherdataservice.service;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import tn.esprit.weatherdataservice.dto.WeatherObservationRequest;

import tn.esprit.weatherdataservice.exception.ResourceNotFoundException;
import tn.esprit.weatherdataservice.model.WeatherObservation;
import tn.esprit.weatherdataservice.repository.WeatherObservationRepository;
import tn.esprit.weatherdataservice.producer.WeatherUpdatedProducer;
@Service
public class WeatherObservationService {
    private final WeatherObservationRepository repo;
    private final WeatherUpdatedProducer weatherUpdatedProducer;



    public WeatherObservationService(WeatherObservationRepository repo,
                                     WeatherUpdatedProducer weatherUpdatedProducer) {   // ← modifié
        this.repo = repo;
        this.weatherUpdatedProducer = weatherUpdatedProducer;
    }

    public WeatherObservation create(WeatherObservationRequest r) {
        WeatherObservation saved = repo.save(toDoc(null, r));
        weatherUpdatedProducer.publishObservation(saved);  // asynchrone : ne retarde pas la réponse REST
        return saved;
    }

    // get / search / update / delete / toDoc : inchangés

    public WeatherObservation get(String id) {
        return repo.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Observation " + id + " introuvable"));
    }

    public Page<WeatherObservation> search(Long cityId, Instant from, Instant to, Pageable p) {
        if (from != null && to != null)
            return repo.findByCityIdAndObservedAtBetweenOrderByObservedAtDesc(cityId, from, to, p);
        return repo.findByCityIdOrderByObservedAtDesc(cityId, p);
    }

    /** Dernière observation connue d'une ville (vide si aucune) — utilisé par les appels inter-services. */
    public Optional<WeatherObservation> latest(Long cityId) {
        return Optional.ofNullable(repo.findTopByCityIdOrderByObservedAtDesc(cityId));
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