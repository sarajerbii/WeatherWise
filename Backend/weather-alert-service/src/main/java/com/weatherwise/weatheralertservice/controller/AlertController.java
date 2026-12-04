package com.weatherwise.weatheralertservice.controller;

import com.weatherwise.weatheralertservice.dto.AlertNotificationResponse;
import com.weatherwise.weatheralertservice.dto.EvaluateRequest;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.dto.StatusUpdateRequest;
import com.weatherwise.weatheralertservice.dto.WeatherAlertResponse;
import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.exception.ForbiddenException;
import com.weatherwise.weatheralertservice.service.AlertEvaluationService;
import com.weatherwise.weatheralertservice.service.AlertQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Alertes detectees, historique des notifications, supervision ADMIN et detection.
 * Temporaire : X-User-Id et X-User-Role remplacent le JWT Keycloak (sub / roles).
 */
@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private static final String USER_HEADER = "X-User-Id";
    private static final String ROLE_HEADER = "X-User-Role";

    private final AlertQueryService queryService;
    private final AlertEvaluationService evaluationService;

    @GetMapping
    public List<WeatherAlertResponse> myAlerts(
            @RequestParam(required = false) AlertStatus status,
            @RequestHeader(value = USER_HEADER, defaultValue = "demo-user") String userId) {
        return queryService.findMine(userId, status);
    }

    @GetMapping("/notifications")
    public List<AlertNotificationResponse> myNotifications(
            @RequestHeader(value = USER_HEADER, defaultValue = "demo-user") String userId) {
        return queryService.myNotifications(userId);
    }

    @GetMapping("/admin/all")
    public List<WeatherAlertResponse> allAlerts(
            @RequestHeader(value = ROLE_HEADER, required = false) String role) {
        requireAdmin(role);
        return queryService.findAll();
    }

    @GetMapping("/{id}")
    public WeatherAlertResponse findById(@PathVariable Long id,
                                         @RequestHeader(value = USER_HEADER, defaultValue = "demo-user") String userId) {
        return queryService.findById(id, userId);
    }

    @PatchMapping("/{id}/status")
    public WeatherAlertResponse updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody StatusUpdateRequest request,
                                             @RequestHeader(value = USER_HEADER, defaultValue = "demo-user") String userId) {
        return queryService.updateStatus(id, request.status(), userId);
    }

    @GetMapping("/{id}/notifications")
    public List<AlertNotificationResponse> notificationsOfAlert(@PathVariable Long id,
                                                                @RequestHeader(value = USER_HEADER, defaultValue = "demo-user") String userId) {
        return queryService.notificationsOfAlert(id, userId);
    }

    /** Simule / declenche la detection avec une mesure. Reserve ADMIN (appel interne plus tard). */
    @PostMapping("/evaluate")
    public EvaluateResponse evaluate(@Valid @RequestBody EvaluateRequest request,
                                     @RequestHeader(value = ROLE_HEADER, required = false) String role) {
        requireAdmin(role);
        return evaluationService.evaluate(request);
    }

    private void requireAdmin(String role) {
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new ForbiddenException("ADMIN role required (header X-User-Role: ADMIN)");
        }
    }
}
