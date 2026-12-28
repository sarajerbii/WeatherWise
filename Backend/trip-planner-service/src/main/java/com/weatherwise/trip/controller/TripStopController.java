package com.weatherwise.trip.controller;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.weatherwise.trip.dto.StopRequest;
import com.weatherwise.trip.dto.StopResponse;
import com.weatherwise.trip.service.TripStopService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Étapes", description = "Étapes d'un voyage")
@RestController
@RequestMapping("/api/trips/{tripId}/stops")
public class TripStopController {

    private final TripStopService service;

    public TripStopController(TripStopService service) { this.service = service; }

    @Operation(summary = "Ajouter une étape")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StopResponse add(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long tripId,
                            @Valid @RequestBody StopRequest req) {
        return service.add(jwt.getSubject(), tripId, req);
    }

    @Operation(summary = "Lister les étapes")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping
    public List<StopResponse> list(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long tripId) {
        return service.findAll(jwt.getSubject(), tripId);
    }

    @Operation(summary = "Lire une étape")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{stopId}")
    public StopResponse get(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long tripId, @PathVariable Long stopId) {
        return service.findById(jwt.getSubject(), tripId, stopId);
    }

    @Operation(summary = "Modifier une étape")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @PutMapping("/{stopId}")
    public StopResponse update(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long tripId,
                               @PathVariable Long stopId, @Valid @RequestBody StopRequest req) {
        return service.update(jwt.getSubject(), tripId, stopId, req);
    }

    @Operation(summary = "Supprimer une étape")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @DeleteMapping("/{stopId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long tripId, @PathVariable Long stopId) {
        service.delete(jwt.getSubject(), tripId, stopId);
    }
}
