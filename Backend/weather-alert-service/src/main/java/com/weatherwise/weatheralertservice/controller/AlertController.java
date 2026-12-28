package com.weatherwise.weatheralertservice.controller;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Alertes", description = "Alertes détectées et notifications")
@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertQueryService queryService;
    private final AlertEvaluationService evaluationService;

    @Operation(summary = "Lister mes alertes")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @GetMapping
    public List<WeatherAlertResponse> myAlerts(
            @RequestParam(required = false) AlertStatus status,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return queryService.findMine(JwtUserExtractor.userId(jwt), status);
    }

    @Operation(summary = "Historique de mes notifications")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping("/notifications")
    public List<AlertNotificationResponse> myNotifications(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return queryService.myNotifications(JwtUserExtractor.userId(jwt));
    }

    @Operation(summary = "Lister toutes les alertes (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping("/admin/all")
    public List<WeatherAlertResponse> allAlerts() {
        return queryService.findAll();
    }

    @Operation(summary = "Lire une alerte")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public WeatherAlertResponse findById(@PathVariable Long id,
                                         @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return queryService.findById(id, JwtUserExtractor.userId(jwt));
    }

    @Operation(summary = "Changer le statut d'une alerte (publie alert.resolved)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @PatchMapping("/{id}/status")
    public WeatherAlertResponse updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody StatusUpdateRequest request,
                                             @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return queryService.updateStatus(id, request.status(), JwtUserExtractor.userId(jwt));
    }

    @Operation(summary = "Notifications d'une alerte")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}/notifications")
    public List<AlertNotificationResponse> notificationsOfAlert(@PathVariable Long id,
                                                                @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return queryService.notificationsOfAlert(id, JwtUserExtractor.userId(jwt));
    }

    /** Declenche la detection avec une mesure. Reserve ADMIN (via SecurityConfig). */
    @Operation(summary = "Déclencher la détection avec une mesure (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @PostMapping("/evaluate")
    public EvaluateResponse evaluate(@Valid @RequestBody EvaluateRequest request) {
        return evaluationService.evaluate(request);
    }
}
