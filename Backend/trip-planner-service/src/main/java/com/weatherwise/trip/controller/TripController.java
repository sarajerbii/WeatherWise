package com.weatherwise.trip.controller;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.weatherwise.trip.dto.*;
import com.weatherwise.trip.service.TripService;
import com.weatherwise.trip.service.TripWeatherService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Voyages", description = "Voyages de l'utilisateur connecté")
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;
    private final TripWeatherService weatherService;
    private final com.weatherwise.trip.service.TripFullSummaryService fullSummaryService;

    public TripController(TripService tripService, TripWeatherService weatherService,
                          com.weatherwise.trip.service.TripFullSummaryService fullSummaryService) {
        this.tripService = tripService;
        this.weatherService = weatherService;
        this.fullSummaryService = fullSummaryService;
    }

    @Operation(summary = "Créer un voyage")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse create(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TripRequest req) {
        return tripService.create(jwt.getSubject(), req);
    }

    @Operation(summary = "Lister mes voyages")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping
    public List<TripResponse> list(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return tripService.findAll(jwt.getSubject());
    }

    @Operation(summary = "Lire un voyage")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public TripResponse get(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return tripService.findById(jwt.getSubject(), id);
    }

    @Operation(summary = "Résumé météo du voyage")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}/summary")
    public TripSummaryResponse summary(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return weatherService.summary(jwt.getSubject(), id, jwt.getTokenValue());
    }

    @Operation(summary = "Résumé complet : ville, météo, alertes, air et conseils (OpenFeign vers 5 services)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}/full-summary")
    public com.weatherwise.trip.dto.TripFullSummaryResponse fullSummary(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                                                       @PathVariable Long id) {
        return fullSummaryService.fullSummary(jwt.getSubject(), id, jwt.getTokenValue());
    }

    @Operation(summary = "Modifier un voyage")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @PutMapping("/{id}")
    public TripResponse update(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @Valid @RequestBody TripRequest req) {
        return tripService.update(jwt.getSubject(), id, req);
    }

    @Operation(summary = "Supprimer un voyage")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        tripService.delete(jwt.getSubject(), id);
    }

    /** Résumé météo + niveau de risque de chaque étape (appelle le Weather-Data-Service). */
    @Operation(summary = "Prévisions et niveau de risque par étape")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}/weather")
    public TripWeatherResponse weather(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return weatherService.refreshWeather(jwt.getSubject(), id, jwt.getTokenValue());
    }

    /** Recommandations par étape (appelle le Weather-Insights-Service). */
    @Operation(summary = "Recommandations par étape (Weather-Insights)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}/recommendations")
    public List<StopRecommendationsResponse> recommendations(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return weatherService.recommendations(jwt.getSubject(), id, jwt.getTokenValue());
    }
}
