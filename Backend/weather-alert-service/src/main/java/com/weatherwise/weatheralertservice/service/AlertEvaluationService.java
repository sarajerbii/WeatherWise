package com.weatherwise.weatheralertservice.service;

import com.weatherwise.weatheralertservice.dto.EvaluateRequest;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.dto.WeatherAlertResponse;
import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.event.AlertEvent;
import com.weatherwise.weatheralertservice.event.AlertTriggeredEvent;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import com.weatherwise.weatheralertservice.repository.AlertRuleRepository;
import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Moteur de detection : compare une mesure meteo aux regles actives,
 * cree les alertes et declenche la notification (asynchrone).
 * Plus tard, la detection planifiee appellera cette meme methode avec les donnees de Weather-Data.
 */
@Service
@RequiredArgsConstructor
public class AlertEvaluationService {

    private final AlertRuleRepository ruleRepository;
    private final WeatherAlertRepository alertRepository;
    private final ApplicationEventPublisher events;

    @Value("${app.alert.expiration-hours:24}")
    private long expirationHours;

    @Value("${app.mail.default-recipient}")
    private String defaultRecipient;

    @Transactional
    public EvaluateResponse evaluate(EvaluateRequest request) {
        List<AlertRule> rules = ruleRepository
                .findByActiveTrueAndParameterAndCityNameIgnoreCase(request.parameter(), request.cityName());

        List<WeatherAlertResponse> triggered = new ArrayList<>();
        int skipped = 0;
        LocalDateTime now = LocalDateTime.now();

        for (AlertRule rule : rules) {
            if (!isExceeded(rule, request.value())) {
                continue;
            }
            // pas de doublon : une alerte ACTIVE non expiree existe deja pour cette regle
            if (alertRepository.existsByRuleIdAndStatusAndExpiresAtAfter(rule.getId(), AlertStatus.ACTIVE, now)) {
                skipped++;
                continue;
            }

            WeatherAlert alert = new WeatherAlert();
            alert.setRule(rule);
            alert.setTriggeredAt(now);
            alert.setMeasuredValue(request.value());
            alert.setSeverity(rule.getSeverity());
            alert.setStatus(AlertStatus.ACTIVE);
            alert.setExpiresAt(now.plusHours(expirationHours));
            alert.setMessage(buildMessage(rule, request.value()));
            alert = alertRepository.save(alert);

            String recipient = (rule.getNotificationEmail() == null || rule.getNotificationEmail().isBlank())
                    ? defaultRecipient : rule.getNotificationEmail();
            String subject = "[WeatherWise] " + rule.getSeverity() + " - " + rule.getName();
            events.publishEvent(new AlertTriggeredEvent(alert.getId(), recipient, subject, alert.getMessage()));
            events.publishEvent(new AlertEvent(AlertEvent.Type.TRIGGERED, alert.getId(), rule.getCityId(),
                    alert.getSeverity().name(), alert.getMessage(), alert.getExpiresAt()));

            triggered.add(WeatherAlertResponse.from(alert));
        }
        return new EvaluateResponse(rules.size(), triggered, skipped);
    }

    private boolean isExceeded(AlertRule rule, double value) {
        double threshold = rule.getThreshold();
        return switch (rule.getOperator()) {
            case GREATER_THAN -> value > threshold;
            case GREATER_OR_EQUAL -> value >= threshold;
            case LESS_THAN -> value < threshold;
            case LESS_OR_EQUAL -> value <= threshold;
        };
    }

    private String buildMessage(AlertRule rule, double value) {
        return String.format(Locale.ROOT, "Alert '%s': %s in %s = %.1f (rule: %s %.1f)",
                rule.getName(), rule.getParameter(), rule.getCityName(), value,
                rule.getOperator(), rule.getThreshold());
    }
}
