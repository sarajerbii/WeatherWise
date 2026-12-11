
package tn.esprit.weatherdataservice.service;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import tn.esprit.weatherdataservice.client.OpenMeteoWeatherClient;
import tn.esprit.weatherdataservice.client.OpenMeteoWeatherClient.FetchedWeatherData;
import tn.esprit.weatherdataservice.event.FavoriteAddedEvent;
import tn.esprit.weatherdataservice.model.Forecast;
import tn.esprit.weatherdataservice.model.Granularity;
import tn.esprit.weatherdataservice.model.ProcessedEvent;
import tn.esprit.weatherdataservice.model.WeatherObservation;
import tn.esprit.weatherdataservice.repository.ForecastRepository;
import tn.esprit.weatherdataservice.repository.ProcessedEventRepository;
import tn.esprit.weatherdataservice.repository.WeatherObservationRepository;
import tn.esprit.weatherdataservice.producer.WeatherUpdatedProducer;

/**
 * Met en cache dans weather_db la météo actuelle et les prévisions d'une ville
 * lors de la réception d'un événement FavoriteAdded,
 * avec idempotence par eventId.
 */
@Service
public class WeatherCacheService {

    private static final Logger log =
            LoggerFactory.getLogger(WeatherCacheService.class);

    private final OpenMeteoWeatherClient openMeteoClient;
    private final WeatherObservationRepository observationRepository;
    private final ForecastRepository forecastRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final WeatherUpdatedProducer weatherUpdatedProducer;

    // Constructeur unique : injection automatique par Spring
    public WeatherCacheService(
            OpenMeteoWeatherClient openMeteoClient,
            WeatherObservationRepository observationRepository,
            ForecastRepository forecastRepository,
            ProcessedEventRepository processedEventRepository,WeatherUpdatedProducer weatherUpdatedProducer
            ) {

        this.openMeteoClient = openMeteoClient;
        this.observationRepository = observationRepository;
        this.forecastRepository = forecastRepository;
        this.processedEventRepository = processedEventRepository;
        this.weatherUpdatedProducer = weatherUpdatedProducer;

    }

    public boolean cacheWeatherForFavorite(FavoriteAddedEvent event) {

        if (event == null
                || event.eventId() == null
                || event.cityId() == null
                || event.latitude() == null
                || event.longitude() == null) {

            log.warn("Événement FavoriteAdded invalide ignoré : {}", event);
            return false;
        }

        // Vérifier si l'événement a déjà été traité
        if (processedEventRepository.existsById(event.eventId())) {
            log.info(
                    "Événement FavoriteAdded déjà traité (eventId={}), ignoré.",
                    event.eventId()
            );
            return false;
        }

        // Récupérer la météo et les prévisions depuis Open-Meteo
        FetchedWeatherData data =
                openMeteoClient.fetchWeatherAndForecasts(
                        event.cityId(),
                        event.latitude(),
                        event.longitude()
                );

        // Enregistrer la météo actuelle
        WeatherObservation obs = data.observation();
        WeatherObservation savedObservation = null;                                   // ← ajouté
        if (obs != null && !observationRepository.existsByCityIdAndObservedAt(obs.cityId(), obs.observedAt())) {
            savedObservation = observationRepository.save(obs);                       // ← on garde l'objet enregistré
        }

        // Mettre à jour les prévisions horaires et journalières
        replaceForecastsFrom(
                event.cityId(),
                Granularity.HOURLY,
                data.hourlyForecasts()
        );

        replaceForecastsFrom(
                event.cityId(),
                Granularity.DAILY,
                data.dailyForecasts()
        );

        // Enregistrer l'événement comme traité
        try {
            processedEventRepository.save(
                    new ProcessedEvent(
                            event.eventId(),
                            "FavoriteAdded",
                            event.cityId(),
                            Instant.now()
                    )
            );

        } catch (DuplicateKeyException ex) {
            log.info(
                    "Événement déjà enregistré concurremment (eventId={}).",
                    event.eventId()
            );
            return false;
        }
        if (savedObservation != null) {
            weatherUpdatedProducer.publishObservation(savedObservation);   // les prévisions sont déjà enregistrées
        }
        log.info(
                "Cache météo mis à jour pour {} (cityId={}, eventId={}, hourly={}, daily={})",
                event.name(),
                event.cityId(),
                event.eventId(),
                data.hourlyForecasts().size(),
                data.dailyForecasts().size()
        );

        return true;
    }

    private void replaceForecastsFrom(
            Long cityId,
            Granularity granularity,
            List<Forecast> forecasts) {

        if (forecasts == null || forecasts.isEmpty()) {
            return;
        }

        Instant minStart = forecasts.stream()
                .map(f -> f.period().startTime())
                .min(Instant::compareTo)
                .orElseThrow();

        forecastRepository.deleteFrom(
                cityId,
                granularity,
                minStart
        );

        forecastRepository.saveAll(forecasts);
    }
}
