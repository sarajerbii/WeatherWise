package tn.esprit.weatherdataservice.producer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Sort;
import tn.esprit.weatherdataservice.dto.WeatherUpdatedDTO;
import tn.esprit.weatherdataservice.model.Forecast;
import tn.esprit.weatherdataservice.model.ForecastPeriod;
import tn.esprit.weatherdataservice.model.Granularity;
import tn.esprit.weatherdataservice.model.WeatherObservation;
import tn.esprit.weatherdataservice.repository.ForecastRepository;

@ExtendWith(MockitoExtension.class)
class WeatherUpdatedProducerTest {

    @Mock private RabbitTemplate rabbitTemplate;
    @Mock private ForecastRepository forecastRepository;

    private WeatherUpdatedProducer producer() {
        return new WeatherUpdatedProducer(rabbitTemplate, forecastRepository,
                "weatherwise.events", "weather.updated", 120);
    }

    private WeatherObservation observationAt(Instant at) {
        return new WeatherObservation("obs-1", 2L, at, 41.0, 30.0, 1008.0, 22.0, 180.0, "Ciel dégagé");
    }

    @Test
    void publishesRecentObservationWithPrecipitationFromHourlyForecast() {
        Instant at = Instant.now().minus(1, ChronoUnit.MINUTES);
        Instant hour = at.truncatedTo(ChronoUnit.HOURS);
        Forecast hourly = new Forecast("f-1", 2L,
                new ForecastPeriod(hour, hour.plus(1, ChronoUnit.HOURS), Granularity.HOURLY),
                41.0, 41.0, 60.0, 2.5, 22.0, "Averses");
        when(forecastRepository.search(eq(2L), eq(Granularity.HOURLY), eq(hour),
                eq(hour.plus(1, ChronoUnit.HOURS)), any(Sort.class))).thenReturn(List.of(hourly));

        producer().publishObservation(observationAt(at));

        ArgumentCaptor<WeatherUpdatedDTO> captor = ArgumentCaptor.forClass(WeatherUpdatedDTO.class);
        verify(rabbitTemplate).convertAndSend(eq("weatherwise.events"), eq("weather.updated"), captor.capture());
        WeatherUpdatedDTO m = captor.getValue();
        assertThat(m.eventType()).isEqualTo("WeatherUpdated");
        assertThat(m.eventId()).isNotBlank();
        assertThat(m.cityId()).isEqualTo(2L);
        assertThat(m.observationId()).isEqualTo("obs-1");
        assertThat(m.temperature()).isEqualTo(41.0);
        assertThat(m.precipitationProbability()).isEqualTo(60.0);
        assertThat(m.precipitationAmount()).isEqualTo(2.5);
    }

    @Test
    void ignoresObservationOlderThanMaxAge() {
        producer().publishObservation(observationAt(Instant.now().minus(5, ChronoUnit.HOURS)));
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void doesNotFailWhenBrokerIsDown() {
        doThrow(new AmqpConnectException(new RuntimeException("broker down")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        assertThatCode(() -> producer()
                .publishObservation(observationAt(Instant.now().minus(1, ChronoUnit.MINUTES))))
                .doesNotThrowAnyException();
    }
}