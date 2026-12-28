package com.weatherwise.user_preferences_service.controller;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.weatherwise.user_preferences_service.dto.DefaultCityRequest;
import com.weatherwise.user_preferences_service.dto.NotificationToggleRequest;
import com.weatherwise.user_preferences_service.dto.UserPreferenceRequest;
import com.weatherwise.user_preferences_service.dto.UserPreferenceResponse;
import com.weatherwise.user_preferences_service.exception.MissingUserIdentityException;
import com.weatherwise.user_preferences_service.service.UserPreferenceService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST des préférences utilisateur (contrat : /api/preferences/**).
 * <p>
 * L'identifiant de l'utilisateur est le claim {@code sub} du JWT émis par Keycloak.
 */
@Tag(name = "Préférences", description = "Préférences de l'utilisateur connecté")
@RestController
@RequestMapping("/api/preferences")
public class UserPreferenceController {

    private final UserPreferenceService service;

    public UserPreferenceController(UserPreferenceService service) {
        this.service = service;
    }

    /** GET /api/preferences/me : lire mes préférences (profil créé si absent). 200 · 401 */
    @Operation(summary = "Lire mes préférences (créées si absentes)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping("/me")
    public UserPreferenceResponse getMine(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return service.getOrCreate(currentUserId(jwt));
    }

    /** PUT /api/preferences/me : remplacer mes préférences. 200 · 400 · 401 */
    @Operation(summary = "Remplacer mes préférences (publie preferences.updated)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @PutMapping("/me")
    public UserPreferenceResponse replaceMine(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UserPreferenceRequest request) {
        return service.replace(currentUserId(jwt), request);
    }

    /** PATCH /api/preferences/me/notifications : activer / couper les notifications. 200 · 400 · 401 */
    @Operation(summary = "Activer ou couper les notifications")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @PatchMapping("/me/notifications")
    public UserPreferenceResponse toggleNotifications(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NotificationToggleRequest request) {
        return service.updateNotifications(currentUserId(jwt), request.notificationsEnabled());
    }

    /**
     * PATCH /api/preferences/me/default-city : choisir ma ville par défaut.
     * Vérifie auprès de City & Favorites (Feign) que la ville est l'un de mes favoris.
     * 200 · 400 · 401 · 409 (pas un favori) · 503 (City & Favorites indisponible)
     */
    @Operation(summary = "Choisir ma ville par défaut parmi mes favoris (OpenFeign)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @ApiResponse(responseCode = "502", description = "Réponse illisible d'un service appelé")
    @ApiResponse(responseCode = "503", description = "Service appelé indisponible")
    @PatchMapping("/me/default-city")
    public UserPreferenceResponse setDefaultCity(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DefaultCityRequest request) {
        return service.updateDefaultCity(currentUserId(jwt), request.defaultCityId());
    }

    /**
     * GET /api/preferences/{userId} : lecture inter-services (utilisée par le Weather-Alert-Service).
     * Réservé au rôle ADMIN ou à un service autorisé (token de service, ex. weather-alert-service) :
     * 200 · 401 · 403 · 404.
     */
    @PreAuthorize("hasRole('ADMIN') or authentication.token.claims['azp'] == 'weather-alert-service'")
    @Operation(summary = "Lire les préférences d'un utilisateur (ADMIN ou Weather-Alert-Service)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{userId}")
    public UserPreferenceResponse getByUserId(@PathVariable String userId) {
        return service.getByUserId(userId);
    }

    /** DELETE /api/preferences/me : réinitialiser mon profil. 204 · 401 */
    @Operation(summary = "Réinitialiser mes préférences")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @DeleteMapping("/me")
    public ResponseEntity<Void> resetMine(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        service.reset(currentUserId(jwt));
        return ResponseEntity.noContent().build();
    }

    /** Identifiant de l'utilisateur courant : claim "sub" du token Keycloak. */
    private String currentUserId(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new MissingUserIdentityException("Identifiant utilisateur absent du token (claim sub)");
        }
        return jwt.getSubject();
    }
}
