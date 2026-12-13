package com.weatherwise.weatheralertservice.service;

import com.weatherwise.weatheralertservice.dto.AlertNotificationResponse;
import com.weatherwise.weatheralertservice.dto.InternalActiveAlertResponse;
import com.weatherwise.weatheralertservice.dto.WeatherAlertResponse;
import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.exception.ConflictException;
import com.weatherwise.weatheralertservice.exception.ForbiddenException;
import com.weatherwise.weatheralertservice.exception.ResourceNotFoundException;
import com.weatherwise.weatheralertservice.event.AlertEvent;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import com.weatherwise.weatheralertservice.repository.AlertNotificationRepository;
import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertQueryService {

    private final WeatherAlertRepository alertRepository;
    private final AlertNotificationRepository notificationRepository;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public List<WeatherAlertResponse> findMine(String userId, AlertStatus status) {
        List<WeatherAlert> alerts = (status == null)
                ? alertRepository.findByRuleUserIdOrderByTriggeredAtDesc(userId)
                : alertRepository.findByRuleUserIdAndStatusOrderByTriggeredAtDesc(userId, status);
        return alerts.stream().map(WeatherAlertResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<WeatherAlertResponse> findAll() {
        return alertRepository.findAllByOrderByTriggeredAtDesc().stream().map(WeatherAlertResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InternalActiveAlertResponse> findActiveForCity(String city) {
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("Query parameter 'city' must not be blank");
        }
        return alertRepository.findActiveByCity(city.trim(), AlertStatus.ACTIVE, LocalDateTime.now())
                .stream()
                .map(InternalActiveAlertResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public WeatherAlertResponse findById(Long id, String userId) {
        return WeatherAlertResponse.from(getOwned(id, userId));
    }

    @Transactional
    public WeatherAlertResponse updateStatus(Long id, AlertStatus newStatus, String userId) {
        WeatherAlert alert = getOwned(id, userId);
        if (newStatus == AlertStatus.ACTIVE) {
            throw new IllegalArgumentException("status must be RESOLVED or EXPIRED");
        }
        if (alert.getStatus() != AlertStatus.ACTIVE) {
            throw new ConflictException("Alert is already " + alert.getStatus());
        }
        alert.setStatus(newStatus);
        WeatherAlert saved = alertRepository.save(alert);
        events.publishEvent(new AlertEvent(AlertEvent.Type.RESOLVED, saved.getId(),
                saved.getRule().getCityId(), saved.getSeverity().name(), saved.getMessage(), saved.getExpiresAt()));
        return WeatherAlertResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AlertNotificationResponse> notificationsOfAlert(Long alertId, String userId) {
        getOwned(alertId, userId);
        return notificationRepository.findByAlertIdOrderByCreatedAtDesc(alertId).stream()
                .map(AlertNotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AlertNotificationResponse> myNotifications(String userId) {
        return notificationRepository.findByAlertRuleUserIdOrderByCreatedAtDesc(userId).stream()
                .map(AlertNotificationResponse::from).toList();
    }

    private WeatherAlert getOwned(Long id, String userId) {
        WeatherAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert " + id + " not found"));
        if (!alert.getRule().getUserId().equals(userId)) {
            throw new ForbiddenException("This alert belongs to another user");
        }
        return alert;
    }
}
