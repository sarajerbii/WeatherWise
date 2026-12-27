package com.weatherwise.trip.service;

import com.weatherwise.trip.entity.TripEnvironmentalData;
import com.weatherwise.trip.entity.TripStatus;
import com.weatherwise.trip.entity.TripStop;
import com.weatherwise.trip.messaging.event.AirQualityUpdatedEvent;
import com.weatherwise.trip.messaging.event.TripEnvironmentalDataUpdatedEvent;
import com.weatherwise.trip.repository.TripEnvironmentalDataRepository;
import com.weatherwise.trip.repository.TripStopRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Associe une mesure d'air aux voyages concernés et l'enregistre. Aucun indice n'est calculé ici. */
@Service
public class TripEnvironmentService {

    private static final Logger log = LoggerFactory.getLogger(TripEnvironmentService.class);

    private final TripStopRepository stopRepository;
    private final TripEnvironmentalDataRepository dataRepository;

    public TripEnvironmentService(TripStopRepository stopRepository,
                                  TripEnvironmentalDataRepository dataRepository) {
        this.stopRepository = stopRepository;
        this.dataRepository = dataRepository;
    }

    /** Retourne les événements à publier : un par voyage concerné. */
    @Transactional
    public List<TripEnvironmentalDataUpdatedEvent> apply(AirQualityUpdatedEvent event) {
        String city = event.city().trim();
        List<TripStop> stops = stopRepository.findConcernedStops(
                city, event.timestamp().toLocalDate(), List.of(TripStatus.PLANNED, TripStatus.ONGOING));
        if (stops.isEmpty()) {
            log.info("Aucun voyage à venir ou en cours pour la ville {} : rien à publier", city);
            return List.of();
        }

        Map<Long, TripEnvironmentalDataUpdatedEvent> byTrip = new LinkedHashMap<>();
        for (TripStop stop : stops) {
            TripEnvironmentalData data = dataRepository.findByStopId(stop.getId())
                    .orElseGet(TripEnvironmentalData::new);
            // Une mesure plus ancienne est ignorée. Une mesure de même date est republiée
            // (nouvel essai après un échec de publication). Après un changement de ville, on remplace.
            if (data.getMeasuredAt() != null && city.equalsIgnoreCase(data.getCity())
                    && data.getMeasuredAt().isAfter(event.timestamp())) {
                log.info("Mesure plus ancienne ignorée pour l'étape {}", stop.getId());
                continue;
            }
            data.setStop(stop);
            data.setCity(city);
            data.setAqi(event.aqi());
            data.setCategory(event.category());
            data.setAirRiskLevel(event.riskLevel());
            data.setMeasuredAt(event.timestamp());
            dataRepository.save(data);
            log.info("Qualité de l'air enregistrée : tripId={}, stopId={}", stop.getTrip().getId(), stop.getId());

            byTrip.putIfAbsent(stop.getTrip().getId(), new TripEnvironmentalDataUpdatedEvent(
                    "TripEnvironmentalDataUpdated", stop.getTrip().getId(), city, event.aqi(),
                    event.category(), event.riskLevel(), event.timestamp()));
        }
        return List.copyOf(byTrip.values());
    }
}
