package tn.esprit.weatherdataservice.producer;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import tn.esprit.weatherdataservice.dto.WeatherUpdatedDTO;
import tn.esprit.weatherdataservice.model.Forecast;
import tn.esprit.weatherdataservice.model.Granularity;
import tn.esprit.weatherdataservice.model.WeatherObservation;
import tn.esprit.weatherdataservice.repository.ForecastRepository;

@Component
public class WeatherUpdatedProducer {

    private static final Logger log = LoggerFactory.getLogger(WeatherUpdatedProducer.class);

    private final RabbitTemplate rabbitTemplate;
    private final ForecastRepository forecastRepository;
    private final String exchange;
    private final String routingKey;
    private final long maxAgeMinutes;

    public WeatherUpdatedProducer(
            RabbitTemplate rabbitTemplate,
            ForecastRepository forecastRepository,
            @Value("${weatherwise.rabbitmq.exchange:weatherwise.events}") String exchange,
            @Value("${weatherwise.rabbitmq.routing-key.weather-updated:weather.updated}") String routingKey,
            @Value("${weatherwise.rabbitmq.publish-max-age-minutes:120}") long maxAgeMinutes) {
        this.rabbitTemplate = rabbitTemplate;
        this.forecastRepository = forecastRepository;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.maxAgeMinutes = maxAgeMinutes;
    }

    /**
     * Publie WeatherUpdated pour une observation déjà enregistrée. Ne bloque jamais l'appelant :
     * si RabbitMQ est indisponible, la donnée reste en base et l'erreur est journalisée.
     */
    public void publishObservation(WeatherObservation obs) {
        if (obs == null || obs.cityId() == null || obs.observedAt() == null) {
            return;
        }
        if (Duration.between(obs.observedAt(), Instant.now()).toMinutes() > maxAgeMinutes) {
            log.info("Observation trop ancienne, WeatherUpdated non publié (cityId={}, observedAt={})",
                    obs.cityId(), obs.observedAt());
            return;
        }

        // précipitations : lues dans la prévision horaire qui couvre l'heure de l'observation
        Double probability = null;
        Double amount = null;
        try {
            Instant hour = obs.observedAt().truncatedTo(ChronoUnit.HOURS);
            List<Forecast> forecasts = forecastRepository.search(
                    obs.cityId(), Granularity.HOURLY, hour, hour.plus(1, ChronoUnit.HOURS),
                    Sort.by("period.startTime").ascending());
            if (!forecasts.isEmpty()) {
                probability = forecasts.get(0).precipitationProbability();
                amount = forecasts.get(0).precipitationAmount();
            }
        } catch (RuntimeException ex) {
            log.warn("Précipitations non jointes au message (cityId={}) : {}", obs.cityId(), ex.getMessage());
        }

        WeatherUpdatedDTO message = new WeatherUpdatedDTO(
                UUID.randomUUID().toString(), "WeatherUpdated", obs.cityId(), obs.id(),
                obs.observedAt().toString(), obs.temperature(), obs.humidity(), obs.pressure(),
                obs.windSpeed(), obs.windDirection(), obs.description(),
                probability, amount, Instant.now().toString());

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, message);   // équivalent de convertAndSend("jobQueue", msg)
            log.info("WeatherUpdated publié (eventId={}, cityId={}, observationId={})",
                    message.eventId(), message.cityId(), message.observationId());
        } catch (AmqpException ex) {
            log.error("Échec de publication WeatherUpdated (cityId={}) : {}", obs.cityId(), ex.getMessage());
        }
    }
}