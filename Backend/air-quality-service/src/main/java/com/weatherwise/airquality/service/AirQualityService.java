package com.weatherwise.airquality.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weatherwise.airquality.client.CityClient;
import com.weatherwise.airquality.client.OpenMeteoClient;
import com.weatherwise.airquality.dto.CityDTO;
import com.weatherwise.airquality.entity.AirQualityIndex;
import com.weatherwise.airquality.entity.AirQualityObservation;
import com.weatherwise.airquality.entity.AqiCategory;
import com.weatherwise.airquality.entity.Pollutant;
import com.weatherwise.airquality.entity.PollutantType;
import com.weatherwise.airquality.event.AirQualityEvent;
import com.weatherwise.airquality.event.AirQualityUpdatedEvent;
import com.weatherwise.airquality.exception.ExternalApiException;
import com.weatherwise.airquality.exception.ResourceNotFoundException;
import com.weatherwise.airquality.producer.AirQualityEventPublisher;
import com.weatherwise.airquality.repository.AirQualityRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AirQualityService {

    private static final int SEUIL_ALERTE = 100;   // AQI au-dessus duquel on publie un événement

    private final AirQualityRepository repository;
    private final OpenMeteoClient openMeteoClient;
    private final CityClient cityClient;
    private final AirQualityEventPublisher publisher;

    public AirQualityService(AirQualityRepository repository,
                             OpenMeteoClient openMeteoClient,
                             CityClient cityClient,
                             AirQualityEventPublisher publisher) {
        this.repository = repository;
        this.openMeteoClient = openMeteoClient;
        this.cityClient = cityClient;
        this.publisher = publisher;
    }

    // ================== CRUD ==================

    public AirQualityObservation create(AirQualityObservation observation) {
        observation.setId(null);
        completerCategorie(observation.getAirQualityIndex());
        AirQualityObservation saved = repository.save(observation);
        publierMesure(saved);           // ASYNCHRONE : Trip-Planner, puis alerte si l'air est mauvais
        return saved;
    }

    public List<AirQualityObservation> getAll() {
        return repository.findAll();
    }

    public AirQualityObservation getById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Observation introuvable : " + id));
    }

    public List<AirQualityObservation> getByCity(Long cityId) {
        return repository.findByCityIdOrderByObservedAtDesc(cityId);
    }

    // Première consultation d'une ville : aucune mesure en base, on la récupère tout de suite.
    // Ensuite, le scheduler la met à jour toutes les 30 minutes.
    public AirQualityObservation getCurrent(Long cityId) {
        return repository.findFirstByCityIdOrderByObservedAtDesc(cityId)
                .orElseGet(() -> refreshForCity(cityId));
    }

    public List<AirQualityObservation> getHistory(Long cityId, LocalDateTime from, LocalDateTime to) {
        return repository.findByCityIdAndObservedAtBetween(cityId, from, to);
    }

    // Historique de toutes les villes suivies
    public List<AirQualityObservation> getHistoryOfAllCities(LocalDateTime from, LocalDateTime to) {
        return repository.findByObservedAtBetweenOrderByObservedAtDesc(from, to);
    }

    public AirQualityObservation update(String id, AirQualityObservation newData) {
        AirQualityObservation existing = getById(id);

        completerCategorie(newData.getAirQualityIndex());
        existing.setCityId(newData.getCityId());
        if (newData.getCityName() != null) {
            existing.setCityName(newData.getCityName());
        }
        existing.setObservedAt(newData.getObservedAt());
        existing.setSource(newData.getSource());
        existing.setPollenLevel(newData.getPollenLevel());
        existing.setPollutants(newData.getPollutants());
        existing.setAirQualityIndex(newData.getAirQualityIndex());

        return repository.save(existing);
    }

    public void delete(String id) {
        AirQualityObservation existing = getById(id);
        repository.delete(existing);
    }

    // ================== Appel de l'API externe ==================

    // Version sans nom de ville (ex : POST /refresh avec seulement les coordonnées)
    public AirQualityObservation refreshFromExternalApi(Long cityId, double latitude, double longitude) {
        return refreshFromExternalApi(cityId, null, latitude, longitude);
    }

    public AirQualityObservation refreshFromExternalApi(Long cityId, String cityName, double latitude, double longitude) {
        try {
            JsonNode current = openMeteoClient.getCurrentAirQuality(latitude, longitude);

            AirQualityObservation observation = new AirQualityObservation();
            observation.setCityId(cityId);
            observation.setCityName(cityName);
            observation.setSource("Open-Meteo");
            observation.setObservedAt(LocalDateTime.parse(current.get("time").asText()));

            List<Pollutant> pollutants = new ArrayList<>();
            addPollutant(pollutants, PollutantType.PM2_5, current, "pm2_5");
            addPollutant(pollutants, PollutantType.PM10, current, "pm10");
            addPollutant(pollutants, PollutantType.O3, current, "ozone");
            addPollutant(pollutants, PollutantType.NO2, current, "nitrogen_dioxide");
            addPollutant(pollutants, PollutantType.SO2, current, "sulphur_dioxide");
            addPollutant(pollutants, PollutantType.CO, current, "carbon_monoxide");
            observation.setPollutants(pollutants);

            if (current.get("us_aqi") == null || current.get("us_aqi").isNull()) {
                throw new ExternalApiException("AQI absent de la réponse Open-Meteo");
            }
            int aqi = current.get("us_aqi").asInt();

            AirQualityIndex index = new AirQualityIndex();
            index.setAqiValue(aqi);
            index.setCategory(getCategory(aqi));
            index.setDominantPollutant(getDominantPollutant(pollutants));
            observation.setAirQualityIndex(index);

            AirQualityObservation saved = repository.save(observation);
            publierMesure(saved);       // ASYNCHRONE : Trip-Planner, puis alerte si l'air est mauvais
            return saved;

        } catch (ExternalApiException e) {
            // Mode dégradé : on renvoie la dernière mesure (sans republier d'événement)
            Optional<AirQualityObservation> last = repository.findFirstByCityIdOrderByObservedAtDesc(cityId);
            if (last.isPresent()) {
                return last.get();
            }
            throw e;
        }
    }

    // SYNCHRONE : je demande les coordonnées au City-Service, puis je récupère la qualité de l'air
    public AirQualityObservation refreshForCity(Long cityId) {
        CityDTO city = cityClient.getCity(cityId);
        return refreshFromExternalApi(cityId, city.name(), city.latitude(), city.longitude());
    }

    // ================== Publication asynchrone (RabbitMQ) ==================

    private void publierMesure(AirQualityObservation obs) {
        publierMiseAJour(obs);
        publierSiAirDegrade(obs);
    }

    // Trip-Planner retrouve les voyages par le NOM de la ville : sans nom, rien à publier
    private void publierMiseAJour(AirQualityObservation obs) {
        AirQualityIndex index = obs.getAirQualityIndex();
        if (index == null || index.getAqiValue() == null || index.getAqiValue() < 0
                || obs.getObservedAt() == null
                || obs.getCityName() == null || obs.getCityName().isBlank()) {
            return;
        }
        int aqi = index.getAqiValue();
        AqiCategory category = index.getCategory() != null ? index.getCategory() : getCategory(aqi);
        try {
            publisher.publishUpdated(AirQualityUpdatedEvent.of(
                    obs.getCityName().trim(), aqi, category.name(), obs.getObservedAt().toString()));
        } catch (Exception e) {
            // RabbitMQ arrêté : le CRUD doit continuer à fonctionner
            System.out.println("RabbitMQ indisponible, événement non publié : " + e.getMessage());
        }
    }

    private void publierSiAirDegrade(AirQualityObservation obs) {
        AirQualityIndex index = obs.getAirQualityIndex();
        if (index == null || index.getAqiValue() == null || index.getAqiValue() <= SEUIL_ALERTE) {
            return;
        }
        AirQualityEvent event = new AirQualityEvent(
                UUID.randomUUID().toString(),
                obs.getCityId(),
                obs.getCityName(),
                index.getAqiValue(),
                index.getCategory() != null ? index.getCategory().name() : null,
                index.getDominantPollutant() != null ? index.getDominantPollutant().name() : null,
                obs.getObservedAt() != null ? obs.getObservedAt().toString() : null
        );
        try {
            publisher.publishDegraded(event);
        } catch (Exception e) {
            // RabbitMQ arrêté : le CRUD doit continuer à fonctionner
            System.out.println("RabbitMQ indisponible, événement non publié : " + e.getMessage());
        }
    }

    // ================== Méthodes privées ==================

    private void addPollutant(List<Pollutant> list, PollutantType type, JsonNode current, String field) {
        JsonNode value = current.get(field);
        if (value != null && !value.isNull()) {
            list.add(new Pollutant(type, value.asDouble(), "µg/m³"));
        }
    }

    // Règle métier : sans catégorie fournie, elle est déduite de la valeur de l'AQI
    private void completerCategorie(AirQualityIndex index) {
        if (index != null && index.getAqiValue() != null && index.getCategory() == null) {
            index.setCategory(getCategory(index.getAqiValue()));
        }
    }

    private AqiCategory getCategory(int aqi) {
        if (aqi <= 50) {
            return AqiCategory.GOOD;
        } else if (aqi <= 100) {
            return AqiCategory.MODERATE;
        } else if (aqi <= 150) {
            return AqiCategory.UNHEALTHY_SENSITIVE;
        } else if (aqi <= 200) {
            return AqiCategory.UNHEALTHY;
        } else if (aqi <= 300) {
            return AqiCategory.VERY_UNHEALTHY;
        } else {
            return AqiCategory.HAZARDOUS;
        }
    }

    private PollutantType getDominantPollutant(List<Pollutant> pollutants) {
        PollutantType dominant = null;
        double maxRatio = 0;

        for (Pollutant p : pollutants) {
            double ratio = p.getValue() / getReference(p.getType());
            if (ratio > maxRatio) {
                maxRatio = ratio;
                dominant = p.getType();
            }
        }
        return dominant;
    }

    private double getReference(PollutantType type) {
        switch (type) {
            case PM2_5: return 15.0;
            case PM10:  return 45.0;
            case O3:    return 100.0;
            case NO2:   return 25.0;
            case SO2:   return 40.0;
            case CO:    return 4000.0;
            default:    return 1.0;
        }
    }
}
