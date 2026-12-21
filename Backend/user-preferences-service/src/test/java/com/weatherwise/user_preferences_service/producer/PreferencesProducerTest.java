package com.weatherwise.user_preferences_service.producer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.user_preferences_service.dto.PreferencesUpdatedEvent;
import com.weatherwise.user_preferences_service.enums.Language;
import com.weatherwise.user_preferences_service.enums.NotificationChannel;
import com.weatherwise.user_preferences_service.enums.TemperatureUnit;
import com.weatherwise.user_preferences_service.enums.WindSpeedUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class PreferencesProducerTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    private PreferencesProducer producer;

    private final PreferencesUpdatedEvent event = new PreferencesUpdatedEvent(
            "user-1", TemperatureUnit.FAHRENHEIT, WindSpeedUnit.MPH, Language.EN, NotificationChannel.EMAIL, false);

    @BeforeEach
    void setUp() {
        producer = new PreferencesProducer(rabbitTemplate, new ObjectMapper());
    }

    @Test
    void envoyerPreferencesModifiees_sendsJsonToThePreferencesUpdatedQueue() {
        producer.envoyerPreferencesModifiees(event);

        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(eq("preferences.updated"), message.capture());
        assertThat(message.getValue())
                .contains("\"userId\":\"user-1\"")
                .contains("\"temperatureUnit\":\"FAHRENHEIT\"")
                .contains("\"language\":\"EN\"")
                .contains("\"notificationsEnabled\":false");
    }

    @Test
    void envoyerPreferencesModifiees_whenRabbitMqIsDown_doesNotFail() {
        doThrow(new AmqpConnectException(new RuntimeException("broker down")))
                .when(rabbitTemplate).convertAndSend(anyString(), any(Object.class));

        assertThatCode(() -> producer.envoyerPreferencesModifiees(event)).doesNotThrowAnyException();
    }
}
