package com.weatherwise.weatheralertservice.service;

import com.weatherwise.weatheralertservice.enums.DeliveryStatus;
import com.weatherwise.weatheralertservice.enums.NotificationChannel;
import com.weatherwise.weatheralertservice.event.AlertTriggeredEvent;
import com.weatherwise.weatheralertservice.model.AlertNotification;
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

/**
 * Envoi ASYNCHRONE des e-mails : la detection n'attend pas le serveur SMTP.
 * Statut PENDING -> SENT ou FAILED, jusqu'a 3 essais.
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

    @Value("${app.mail.from}")
    private String from;

    @Async
    @TransactionalEventListener
    public void onAlertTriggered(AlertTriggeredEvent event) {
        WeatherAlert alert = alertRepository.findById(event.alertId()).orElse(null);
        if (alert == null) {
            return;
        }
        String userId = alert.getRule() != null ? alert.getRule().getUserId() : null;
        if (userId != null) {
            UserPreferenceCache prefs = preferenceCacheRepository.findById(userId).orElse(null);
            if (prefs != null && !prefs.isNotificationsEnabled()) {
                log.info("Notifications desactivees pour l'utilisateur '{}' (preference locale) : e-mail non envoye pour l'alerte {}.",
                        userId, alert.getId());
                return;
            }
        }

        AlertNotification notification = new AlertNotification();
        notification.setAlert(alert);
        notification.setChannel(NotificationChannel.EMAIL);
        notification.setRecipient(event.recipient());
        notification.setContent(event.content());
        notification.setStatus(DeliveryStatus.PENDING);
        notification.setAttempts(0);
        notification = notificationRepository.save(notification);

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            notification.setAttempts(attempt);
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setFrom(from);
                mail.setTo(event.recipient());
                mail.setSubject(event.subject());
                mail.setText(event.content());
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

    private String truncate(String s) {
        if (s == null) {
            return null;
        }
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
