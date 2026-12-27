package com.weatherwise.weatheralertservice.controller;

import com.weatherwise.weatheralertservice.config.JwtUserExtractor;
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
 * Securise par Keycloak JWT (SecurityConfig : ADMIN pour /admin/** et /evaluate, USER/ADMIN pour le reste).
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
        return queryService.findMine(JwtUserExtractor.userId(jwt), status);
    }

    @GetMapping("/notifications")
    public List<AlertNotificationResponse> myNotifications(@AuthenticationPrincipal Jwt jwt) {
        return queryService.myNotifications(JwtUserExtractor.userId(jwt));
    }

    @GetMapping("/admin/all")
    public List<WeatherAlertResponse> allAlerts() {
        return queryService.findAll();
    }

    @GetMapping("/{id}")
    public WeatherAlertResponse findById(@PathVariable Long id,
                                         @AuthenticationPrincipal Jwt jwt) {
        return queryService.findById(id, JwtUserExtractor.userId(jwt));
    }

    @PatchMapping("/{id}/status")
    public WeatherAlertResponse updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody StatusUpdateRequest request,
                                             @AuthenticationPrincipal Jwt jwt) {
        return queryService.updateStatus(id, request.status(), JwtUserExtractor.userId(jwt));
    }

    @GetMapping("/{id}/notifications")
    public List<AlertNotificationResponse> notificationsOfAlert(@PathVariable Long id,
                                                                @AuthenticationPrincipal Jwt jwt) {
        return queryService.notificationsOfAlert(id, JwtUserExtractor.userId(jwt));
    }

    /** Declenche la detection avec une mesure. Reserve ADMIN (via SecurityConfig). */
    @PostMapping("/evaluate")
    public EvaluateResponse evaluate(@Valid @RequestBody EvaluateRequest request) {
        return evaluationService.evaluate(request);
    }
}
