package com.weatherwise.weatheralertservice.controller;

import com.weatherwise.weatheralertservice.dto.AlertNotificationResponse;
import com.weatherwise.weatheralertservice.dto.EvaluateRequest;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.dto.StatusUpdateRequest;
import com.weatherwise.weatheralertservice.dto.WeatherAlertResponse;
import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.service.AlertEvaluationService;
import com.weatherwise.weatheralertservice.service.AlertQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Alertes detectees, historique des notifications, supervision ADMIN et detection.
 * L'utilisateur vient du JWT Keycloak (claim "sub") ; les roles sont controles par SecurityConfig
 * (/api/alerts/admin/** et /api/alerts/evaluate exigent ADMIN).
 */
@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertQueryService queryService;
    private final AlertEvaluationService evaluationService;

    @GetMapping
    public List<WeatherAlertResponse> myAlerts(
            @RequestParam(required = false) AlertStatus status,
            @AuthenticationPrincipal Jwt jwt) {
        return queryService.findMine(jwt.getSubject(), status);
    }

    @GetMapping("/notifications")
    public List<AlertNotificationResponse> myNotifications(@AuthenticationPrincipal Jwt jwt) {
        return queryService.myNotifications(jwt.getSubject());
    }

    @GetMapping("/admin/all")
    public List<WeatherAlertResponse> allAlerts() {
        return queryService.findAll();
    }

    @GetMapping("/{id}")
    public WeatherAlertResponse findById(@PathVariable Long id,
                                         @AuthenticationPrincipal Jwt jwt) {
        return queryService.findById(id, jwt.getSubject());
    }

    @PatchMapping("/{id}/status")
    public WeatherAlertResponse updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody StatusUpdateRequest request,
                                             @AuthenticationPrincipal Jwt jwt) {
        return queryService.updateStatus(id, request.status(), jwt.getSubject());
    }

    @GetMapping("/{id}/notifications")
    public List<AlertNotificationResponse> notificationsOfAlert(@PathVariable Long id,
                                                                @AuthenticationPrincipal Jwt jwt) {
        return queryService.notificationsOfAlert(id, jwt.getSubject());
    }

    /** Simule / declenche la detection avec une mesure. ADMIN uniquement (regle SecurityConfig). */
    @PostMapping("/evaluate")
    public EvaluateResponse evaluate(@Valid @RequestBody EvaluateRequest request) {
        return evaluationService.evaluate(request);
    }
}
