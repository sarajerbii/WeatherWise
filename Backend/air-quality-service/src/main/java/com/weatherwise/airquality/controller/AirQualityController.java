package com.weatherwise.airquality.controller;

import com.weatherwise.airquality.dto.AirQualityRequest;
import com.weatherwise.airquality.dto.AirQualityResponse;
import com.weatherwise.airquality.service.AirQualityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/air-quality")
@Tag(name = "Air Quality", description = "Gestion de la qualité de l'air (AQI, polluants, historique)")
public class AirQualityController {

    private final AirQualityService service;

    public AirQualityController(AirQualityService service) {
        this.service = service;
    }

    // POST /api/air-quality
    @Operation(summary = "Créer une observation de qualité de l'air")
    @ApiResponse(responseCode = "201", description = "Observation créée")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AirQualityResponse create(@Valid @RequestBody AirQualityRequest request) {
        return AirQualityResponse.from(service.create(request.toEntity()));
    }

    // GET /api/air-quality
    @Operation(summary = "Lister toutes les observations")
    @ApiResponse(responseCode = "200", description = "Liste des observations")
    @GetMapping
    public List<AirQualityResponse> getAll() {
        return AirQualityResponse.from(service.getAll());
    }

    // GET /api/air-quality/{id}
    @Operation(summary = "Récupérer une observation par ID")
    @ApiResponse(responseCode = "200", description = "Observation trouvée")
    @ApiResponse(responseCode = "404", description = "Observation introuvable")
    @GetMapping("/{id}")
    public AirQualityResponse getById(
            @Parameter(description = "Identifiant MongoDB de l'observation") @PathVariable String id) {
        return AirQualityResponse.from(service.getById(id));
    }

    // GET /api/air-quality/city/1
    @Operation(summary = "Lister les observations d'une ville (la plus récente en premier)")
    @ApiResponse(responseCode = "200", description = "Liste des observations de la ville")
    @GetMapping("/city/{cityId}")
    public List<AirQualityResponse> getByCity(
            @Parameter(description = "Identifiant de la ville") @PathVariable Long cityId) {
        return AirQualityResponse.from(service.getByCity(cityId));
    }

    // GET /api/air-quality/city/1/current
    @Operation(summary = "Récupérer la dernière mesure d'une ville",
            description = "Première consultation d'une ville : la mesure est récupérée depuis Open-Meteo et enregistrée.")
    @ApiResponse(responseCode = "200", description = "Dernière mesure de la ville")
    @ApiResponse(responseCode = "404", description = "Ville introuvable")
    @ApiResponse(responseCode = "502", description = "Aucune mesure en base et City-Service ou API externe indisponible")
    @GetMapping("/city/{cityId}/current")
    public AirQualityResponse getCurrent(
            @Parameter(description = "Identifiant de la ville") @PathVariable Long cityId) {
        return AirQualityResponse.from(service.getCurrent(cityId));
    }

    // GET /api/air-quality/city/1/history?from=2026-11-01T00:00:00&to=2026-11-30T23:59:59
    @Operation(summary = "Historique des mesures d'une ville entre deux dates")
    @ApiResponse(responseCode = "200", description = "Mesures de la période")
    @GetMapping("/city/{cityId}/history")
    public List<AirQualityResponse> getHistory(
            @Parameter(description = "Identifiant de la ville") @PathVariable Long cityId,
            @Parameter(description = "Début (ex: 2026-11-01T00:00:00)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @Parameter(description = "Fin (ex: 2026-11-30T23:59:59)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return AirQualityResponse.from(service.getHistory(cityId, from, to));
    }

    // GET /api/air-quality/history?from=2026-11-01T00:00:00&to=2026-11-30T23:59:59
    @Operation(summary = "Historique des mesures de toutes les villes entre deux dates")
    @ApiResponse(responseCode = "200", description = "Mesures de la période, la plus récente en premier")
    @GetMapping("/history")
    public List<AirQualityResponse> getHistoryOfAllCities(
            @Parameter(description = "Début (ex: 2026-11-01T00:00:00)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @Parameter(description = "Fin (ex: 2026-11-30T23:59:59)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return AirQualityResponse.from(service.getHistoryOfAllCities(from, to));
    }

    // PUT /api/air-quality/{id}
    @Operation(summary = "Modifier une observation")
    @ApiResponse(responseCode = "200", description = "Observation modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @ApiResponse(responseCode = "404", description = "Observation introuvable")
    @PutMapping("/{id}")
    public AirQualityResponse update(
            @Parameter(description = "Identifiant MongoDB de l'observation") @PathVariable String id,
            @Valid @RequestBody AirQualityRequest request) {
        return AirQualityResponse.from(service.update(id, request.toEntity()));
    }

    // DELETE /api/air-quality/{id}
    @Operation(summary = "Supprimer une observation")
    @ApiResponse(responseCode = "204", description = "Observation supprimée")
    @ApiResponse(responseCode = "404", description = "Observation introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Identifiant MongoDB de l'observation") @PathVariable String id) {
        service.delete(id);
    }

    // POST /api/air-quality/city/1/refresh?latitude=36.8065&longitude=10.1815
    @Operation(summary = "Récupérer la mesure actuelle depuis l'API Open-Meteo et l'enregistrer",
            description = "Si l'API externe est indisponible, renvoie la dernière mesure enregistrée.")
    @ApiResponse(responseCode = "200", description = "Mesure récupérée et enregistrée")
    @ApiResponse(responseCode = "502", description = "API externe indisponible et aucune mesure en base")
    @PostMapping("/city/{cityId}/refresh")
    public AirQualityResponse refresh(
            @Parameter(description = "Identifiant de la ville") @PathVariable Long cityId,
            @Parameter(description = "Latitude (ex: 36.8065 pour Tunis)") @RequestParam @DecimalMin("-90") @DecimalMax("90") double latitude,
            @Parameter(description = "Longitude (ex: 10.1815 pour Tunis)") @RequestParam @DecimalMin("-180") @DecimalMax("180") double longitude,
            @Parameter(description = "Nom de la ville (facultatif, utile pour les alertes)")
            @RequestParam(required = false) String cityName) {
        return AirQualityResponse.from(service.refreshFromExternalApi(cityId, cityName, latitude, longitude));
    }

    // POST /api/air-quality/city/1/refresh-auto  (sans latitude ni longitude)
    @Operation(summary = "Récupérer la qualité de l'air d'une ville en demandant ses coordonnées au City-Service")
    @ApiResponse(responseCode = "200", description = "Mesure récupérée et enregistrée")
    @ApiResponse(responseCode = "404", description = "Ville introuvable")
    @ApiResponse(responseCode = "502", description = "City-Service ou API externe indisponible")
    @PostMapping("/city/{cityId}/refresh-auto")
    public AirQualityResponse refreshAuto(
            @Parameter(description = "Identifiant de la ville") @PathVariable Long cityId) {
        return AirQualityResponse.from(service.refreshForCity(cityId));
    }

    // Port de l'instance (sert à tester le load balancing du gateway)
    @Value("${server.port}")
    private String port;

    // GET /api/air-quality/instance
    @Operation(summary = "Indiquer quelle instance répond (test du load balancing)")
    @ApiResponse(responseCode = "200", description = "Port de l'instance qui a répondu")
    @GetMapping("/instance")
    public String instance() {
        return "Réponse de l'instance sur le port " + port;
    }
}
