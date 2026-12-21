package com.weatherwise.weatheralertservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.weatheralertservice.enums.ComparisonOperator;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.event.AlertTriggeredEvent;
import com.weatherwise.weatheralertservice.model.AlertNotification;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.model.UserPreferenceCache;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import com.weatherwise.weatheralertservice.repository.AlertNotificationRepository;
import com.weatherwise.weatheralertservice.repository.UserPreferenceCacheRepository;
import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import com.weatherwise.weatheralertservice.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PreferencesUpdatedListenerTest {

    @Mock
    private UserPreferenceCacheRepository preferenceCacheRepository;
    @Mock
    private JavaMailSender mailSender;
    @Mock
    private WeatherAlertRepository alertRepository;
    @Mock
    private AlertNotificationRepository notificationRepository;

    @Test
    void handlePreferencesUpdated_parsesStringJsonFromUserPreferencesService() {
        PreferencesUpdatedListener listener = new PreferencesUpdatedListener(
                new ObjectMapper(), preferenceCacheRepository);

        String json = """
                {
                  "userId": "amine",
                  "temperatureUnit": "FAHRENHEIT",
                  "windSpeedUnit": "KM_H",
                  "language": "FR",
                  "notificationChannel": "EMAIL",
                  "notificationsEnabled": false
                }
                """;
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN);
        Message msg = new Message(json.getBytes(StandardCharsets.UTF_8), props);

        listener.handlePreferencesUpdated(msg);

        ArgumentCaptor<UserPreferenceCache> captor = ArgumentCaptor.forClass(UserPreferenceCache.class);
        verify(preferenceCacheRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo("amine");
        assertThat(captor.getValue().isNotificationsEnabled()).isFalse();
        assertThat(captor.getValue().getLanguage()).isEqualTo("FR");
        assertThat(captor.getValue().getTemperatureUnit()).isEqualTo("FAHRENHEIT");
        assertThat(captor.getValue().getWindSpeedUnit()).isEqualTo("KM_H");
    }

    @Test
    void notificationService_skipsEmailWhenUserDisabledNotificationsInCache() {
        AlertRule rule = new AlertRule();
        rule.setUserId("amine");
        WeatherAlert alert = new WeatherAlert();
        alert.setId(5L);
        alert.setRule(rule);

        when(alertRepository.findById(5L)).thenReturn(Optional.of(alert));
        when(preferenceCacheRepository.findById("amine")).thenReturn(Optional.of(
                new UserPreferenceCache("amine", false, "FR", "CELSIUS", "KM_H", "EMAIL", Instant.now())));

        NotificationService notificationService = new NotificationService(
                mailSender, alertRepository, notificationRepository, preferenceCacheRepository);
        notificationService.onAlertTriggered(new AlertTriggeredEvent(5L, "amine@weatherwise.local", "Subj", "Body"));

        verifyNoInteractions(mailSender, notificationRepository);
    }

    @Test
    void notificationService_appliesLanguageAndFahrenheitUnitFromCache() {
        AlertRule rule = new AlertRule();
        rule.setUserId("amine");
        rule.setName("Chaleur Tunis");
        rule.setCityName("Tunis");
        rule.setParameter(WeatherParameter.TEMPERATURE);
        rule.setOperator(ComparisonOperator.GREATER_THAN);
        rule.setThreshold(35.0);

        WeatherAlert alert = new WeatherAlert();
        alert.setId(7L);
        alert.setRule(rule);
        alert.setSeverity(Severity.WARNING);
        alert.setMeasuredValue(40.0);

        when(alertRepository.findById(7L)).thenReturn(Optional.of(alert));
        when(preferenceCacheRepository.findById("amine")).thenReturn(Optional.of(
                new UserPreferenceCache("amine", true, "FR", "FAHRENHEIT", "KM_H", "EMAIL", Instant.now())));
        when(notificationRepository.save(any(AlertNotification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationService notificationService = new NotificationService(
                mailSender, alertRepository, notificationRepository, preferenceCacheRepository);
        notificationService.onAlertTriggered(new AlertTriggeredEvent(7L, "amine@weatherwise.local", "Old", "OldBody"));

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        assertThat(mailCaptor.getValue().getSubject()).contains("Alerte WARNING - Chaleur Tunis");
        assertThat(mailCaptor.getValue().getText()).contains("104.0 °F");
        assertThat(mailCaptor.getValue().getText()).contains("95.0 °F");
    }
}
