package com.weatherwise.weatheralertservice.service;

import com.weatherwise.weatheralertservice.enums.DeliveryStatus;
import com.weatherwise.weatheralertservice.enums.NotificationChannel;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.event.AlertTriggeredEvent;
import com.weatherwise.weatheralertservice.model.AlertNotification;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.model.UserPreferenceCache;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import com.weatherwise.weatheralertservice.repository.AlertNotificationRepository;
import com.weatherwise.weatheralertservice.repository.UserPreferenceCacheRepository;
import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Envoi ASYNCHRONE des e-mails : la detection n'attend pas le serveur SMTP.
 * Statut PENDING -> SENT ou FAILED, jusqu'a 3 essais.
 * Applique les preferences utilisateur (notificationsEnabled, langue FR/EN/AR, unites)
 * recues en asynchrone depuis user-preferences-service via RabbitMQ.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private static final int MAX_ATTEMPTS = 3;

    private final JavaMailSender mailSender;
    private final WeatherAlertRepository alertRepository;
    private final AlertNotificationRepository notificationRepository;
    private final UserPreferenceCacheRepository preferenceCacheRepository;

    @Value("${app.mail.from:alerts@weatherwise.local}")
    private String from;

    @Async
    @TransactionalEventListener
    public void onAlertTriggered(AlertTriggeredEvent event) {
        WeatherAlert alert = alertRepository.findById(event.alertId()).orElse(null);
        if (alert == null) {
            return;
        }

        UserPreferenceCache prefs = null;
        AlertRule rule = alert.getRule();
        if (rule != null && rule.getUserId() != null) {
            prefs = preferenceCacheRepository.findById(rule.getUserId()).orElse(null);
            if (prefs != null && !prefs.isNotificationsEnabled()) {
                log.info("Notifications desactivees pour l'utilisateur '{}' (preference locale) : e-mail non envoye pour l'alerte {}.",
                        rule.getUserId(), alert.getId());
                return;
            }
        }

        String subject = (prefs != null && rule != null)
                ? formatSubject(alert, rule, prefs)
                : event.subject();
        String content = (prefs != null && rule != null)
                ? formatContent(alert, rule, prefs)
                : event.content();

        AlertNotification notification = new AlertNotification();
        notification.setAlert(alert);
        notification.setChannel(NotificationChannel.EMAIL);
        notification.setRecipient(event.recipient());
        notification.setContent(content);
        notification.setStatus(DeliveryStatus.PENDING);
        notification.setAttempts(0);
        notification = notificationRepository.save(notification);

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            notification.setAttempts(attempt);
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setFrom(from);
                mail.setTo(event.recipient());
                mail.setSubject(subject);
                mail.setText(content);
                mailSender.send(mail);

                notification.setStatus(DeliveryStatus.SENT);
                notification.setSentAt(LocalDateTime.now());
                notification.setErrorMessage(null);
                break;
            } catch (MailException e) {
                notification.setStatus(DeliveryStatus.FAILED);
                notification.setErrorMessage(truncate(e.getMessage()));
                log.warn("E-mail attempt {}/{} failed for alert {}: {}", attempt, MAX_ATTEMPTS,
                        event.alertId(), e.getMessage());
            }
        }
        notificationRepository.save(notification);
    }

    private String formatSubject(WeatherAlert alert, AlertRule rule, UserPreferenceCache prefs) {
        String lang = prefs.getLanguage() != null ? prefs.getLanguage().toUpperCase(Locale.ROOT) : "EN";
        return switch (lang) {
            case "FR" -> "[WeatherWise] Alerte " + alert.getSeverity() + " - " + rule.getName();
            case "AR" -> "[WeatherWise] تنبيه " + alert.getSeverity() + " - " + rule.getName();
            default -> "[WeatherWise] " + alert.getSeverity() + " - " + rule.getName();
        };
    }

    private String formatContent(WeatherAlert alert, AlertRule rule, UserPreferenceCache prefs) {
        String valueText = formatMeasurement(rule.getParameter(), alert.getMeasuredValue(), prefs);
        String thresholdText = formatMeasurement(rule.getParameter(), rule.getThreshold(), prefs);
        String lang = prefs.getLanguage() != null ? prefs.getLanguage().toUpperCase(Locale.ROOT) : "EN";
        return switch (lang) {
            case "FR" -> String.format(Locale.ROOT, "Alerte '%s' : %s a %s = %s (regle : %s %s)",
                    rule.getName(), rule.getParameter(), rule.getCityName(), valueText,
                    rule.getOperator(), thresholdText);
            case "AR" -> String.format(Locale.ROOT, "تنبيه '%s': %s في %s = %s (الحد: %s %s)",
                    rule.getName(), rule.getParameter(), rule.getCityName(), valueText,
                    rule.getOperator(), thresholdText);
            default -> String.format(Locale.ROOT, "Alert '%s': %s in %s = %s (rule: %s %s)",
                    rule.getName(), rule.getParameter(), rule.getCityName(), valueText,
                    rule.getOperator(), thresholdText);
        };
    }

    private String formatMeasurement(WeatherParameter parameter, Double value, UserPreferenceCache prefs) {
        if (value == null) {
            return "N/A";
        }
        if (parameter == WeatherParameter.TEMPERATURE) {
            if ("FAHRENHEIT".equalsIgnoreCase(prefs.getTemperatureUnit())) {
                double f = value * 9.0 / 5.0 + 32.0;
                return String.format(Locale.ROOT, "%.1f °F", f);
            }
            return String.format(Locale.ROOT, "%.1f °C", value);
        }
        if (parameter == WeatherParameter.WIND_SPEED) {
            if ("M_S".equalsIgnoreCase(prefs.getWindSpeedUnit())) {
                return String.format(Locale.ROOT, "%.1f m/s", value / 3.6);
            }
            if ("MPH".equalsIgnoreCase(prefs.getWindSpeedUnit())) {
                return String.format(Locale.ROOT, "%.1f mph", value * 0.621371);
            }
            return String.format(Locale.ROOT, "%.1f km/h", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private String truncate(String s) {
        if (s == null) {
            return null;
        }
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
