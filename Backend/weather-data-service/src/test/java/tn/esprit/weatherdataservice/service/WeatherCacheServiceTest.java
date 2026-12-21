package tn.esprit.weatherdataservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import tn.esprit.weatherdataservice.client.CityClient;
import tn.esprit.weatherdataservice.client.OpenMeteoWeatherClient;
import tn.esprit.weatherdataservice.client.OpenMeteoWeatherClient.FetchedWeatherData;
import tn.esprit.weatherdataservice.config.RabbitMqConfig;
import tn.esprit.weatherdataservice.event.FavoriteAddedEvent;
import tn.esprit.weatherdataservice.event.FavoriteAddedListener;
import tn.esprit.weatherdataservice.model.Forecast;
import tn.esprit.weatherdataservice.model.ForecastPeriod;
import tn.esprit.weatherdataservice.model.Granularity;
import tn.esprit.weatherdataservice.model.ProcessedEvent;
import tn.esprit.weatherdataservice.model.WeatherObservation;
import tn.esprit.weatherdataservice.repository.ForecastRepository;
import tn.esprit.weatherdataservice.repository.ProcessedEventRepository;
import tn.esprit.weatherdataservice.repository.WeatherObservationRepository;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import tn.esprit.weatherdataservice.producer.WeatherUpdatedProducer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherCacheServiceTest {

    @Mock
    private OpenMeteoWeatherClient openMeteoClient;

    @Mock
    private CityClient cityClient;

    @Mock
    private WeatherObservationRepository observationRepository;

    @Mock
    private ForecastRepository forecastRepository;

    @Mock
    private ProcessedEventRepository processedEventRepository;
    @Mock
    private WeatherUpdatedProducer weatherUpdatedProducer;

    @Test
    void cachesWeatherAndForecastsAndRecordsEventId() {
        WeatherCacheService service = new WeatherCacheService(
                openMeteoClient, cityClient, observationRepository, forecastRepository, processedEventRepository,weatherUpdatedProducer);

        FavoriteAddedEvent event = new FavoriteAddedEvent("evt-1", "user-1", 4L, "Paris", 48.85, 2.35);
        Instant now = Instant.parse("2026-12-03T15:00:00Z");

        WeatherObservation obs = new WeatherObservation(
                null, 4L, now, 12.0, 75.0, 1015.0, 10.0, 180.0, "Ciel dégagé");
        Forecast hourly = new Forecast(
                null, 4L, new ForecastPeriod(now, now.plusSeconds(3600), Granularity.HOURLY),
                12.0, 12.0, 10.0, 0.0, 10.0, "Ciel dégagé");
        Forecast daily = new Forecast(
                null, 4L, new ForecastPeriod(now, now.plusSeconds(86400), Granularity.DAILY),
                7.0, 13.0, 20.0, 0.5, 14.0, "Partiellement nuageux");
        when(observationRepository.save(obs)).thenReturn(obs);
        when(processedEventRepository.existsById("evt-1")).thenReturn(false);
        when(openMeteoClient.fetchWeatherAndForecasts(4L, 48.85, 2.35))
                .thenReturn(new FetchedWeatherData(obs, List.of(hourly), List.of(daily)));
        when(observationRepository.existsByCityIdAndObservedAt(4L, now)).thenReturn(false);

        boolean processed = service.cacheWeatherForFavorite(event);

        assertThat(processed).isTrue();
        verify(observationRepository).save(obs);
        verify(forecastRepository).deleteFrom(4L, Granularity.HOURLY, now);
        verify(forecastRepository).deleteFrom(4L, Granularity.DAILY, now);
        verify(forecastRepository).saveAll(List.of(hourly));
        verify(forecastRepository).saveAll(List.of(daily));
        verify(processedEventRepository).save(any(ProcessedEvent.class));
        verify(weatherUpdatedProducer).publishObservation(obs);
    }

    @Test
    void skipsAlreadyProcessedEventIdForIdempotency() {
        WeatherCacheService service = new WeatherCacheService(
                openMeteoClient, cityClient, observationRepository, forecastRepository, processedEventRepository,weatherUpdatedProducer);

        FavoriteAddedEvent duplicate = new FavoriteAddedEvent("evt-1", "user-1", 4L, "Paris", 48.85, 2.35);
        when(processedEventRepository.existsById("evt-1")).thenReturn(true);

        boolean processed = service.cacheWeatherForFavorite(duplicate);

        assertThat(processed).isFalse();
        verifyNoInteractions(openMeteoClient, observationRepository, forecastRepository,weatherUpdatedProducer);
        verify(processedEventRepository, never()).save(any());
    }

    @Test
    void listenerDelegatesAndConverterDeserializesCrossServicePayload() {
        WeatherCacheService cacheService = org.mockito.Mockito.mock(WeatherCacheService.class);
        FavoriteAddedListener listener = new FavoriteAddedListener(cacheService);

        FavoriteAddedEvent event = new FavoriteAddedEvent("evt-2", "sub-99", 4L, "Paris", 48.85, 2.35);
        listener.handleFavoriteAdded(event);
        verify(cacheService).cacheWeatherForFavorite(event);

        MessageConverter converter = new RabbitMqConfig().messageConverter();
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setHeader("__TypeId__", "tn.esprit.cityfavoritesservice.event.FavoriteAddedEvent");
        props.setInferredArgumentType(FavoriteAddedEvent.class);

        String payload = """
                {"eventId":"evt-2","userId":"sub-99","cityId":4,"name":"Paris","latitude":48.85,"longitude":2.35}
                """;
        Message message = new Message(payload.getBytes(StandardCharsets.UTF_8), props);

        Object converted = converter.fromMessage(message);
        assertThat(converted).isEqualTo(event);
    }
}
