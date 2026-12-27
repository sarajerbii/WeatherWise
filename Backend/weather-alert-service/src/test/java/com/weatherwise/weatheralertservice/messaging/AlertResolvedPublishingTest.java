package com.weatherwise.weatheralertservice.messaging;

import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.enums.ComparisonOperator;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.event.AlertTriggeredMessage;
import com.weatherwise.weatheralertservice.exception.ConflictException;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import com.weatherwise.weatheralertservice.repository.AlertRuleRepository;
import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import com.weatherwise.weatheralertservice.service.AlertQueryService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/** Cloturer une alerte publie "alert.resolved" apres le commit (vraie transaction, base H2). */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "app.scheduler.enabled=false",
        "app.rabbitmq.enabled=true",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
@ActiveProfiles("h2")
class AlertResolvedPublishingTest {

    @MockitoBean
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private AlertQueryService service;
    @Autowired
    private AlertRuleRepository rules;
    @Autowired
    private WeatherAlertRepository alerts;

    @ParameterizedTest
    @EnumSource(value = AlertStatus.class, names = {"RESOLVED", "EXPIRED"})
    void closingAnAlertPublishesAlertResolvedOnce(AlertStatus status) {
        Long alertId = activeAlert();

        service.updateStatus(alertId, status, "amine");

        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate, timeout(5000))
                .convertAndSend(eq("weatherwise.events"), eq("alert.resolved"), sent.capture());
        AlertTriggeredMessage message = (AlertTriggeredMessage) sent.getValue();
        assertThat(message.eventType()).isEqualTo("AlertResolved");
        assertThat(message.alertId()).isEqualTo(alertId);
        assertThat(message.cityId()).isEqualTo(1L);

        // deja cloturee : refusee, et aucun second message
        assertThatThrownBy(() -> service.updateStatus(alertId, status, "amine"))
                .isInstanceOf(ConflictException.class);
        verify(rabbitTemplate, after(300).times(1))
                .convertAndSend(eq("weatherwise.events"), eq("alert.resolved"), any(Object.class));
    }

    private Long activeAlert() {
        AlertRule rule = new AlertRule();
        rule.setName("Canicule");
        rule.setParameter(WeatherParameter.TEMPERATURE);
        rule.setOperator(ComparisonOperator.GREATER_THAN);
        rule.setThreshold(38.0);
        rule.setSeverity(Severity.WARNING);
        rule.setActive(true);
        rule.setCityName("Tunis");
        rule.setCityId(1L);
        rule.setUserId("amine");
        rule = rules.save(rule);

        WeatherAlert alert = new WeatherAlert();
        alert.setRule(rule);
        alert.setTriggeredAt(LocalDateTime.now());
        alert.setMeasuredValue(41.0);
        alert.setSeverity(Severity.WARNING);
        alert.setStatus(AlertStatus.ACTIVE);
        alert.setMessage("Alert msg");
        alert.setExpiresAt(LocalDateTime.now().plusHours(24));
        return alerts.save(alert).getId();
    }
}
