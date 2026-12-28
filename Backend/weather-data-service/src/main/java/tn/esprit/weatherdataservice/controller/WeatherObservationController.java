package tn.esprit.weatherdataservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.weatherdataservice.dto.ObservationDetails;
import tn.esprit.weatherdataservice.dto.WeatherObservationRequest;
import tn.esprit.weatherdataservice.dto.WeatherObservationResponse;
import tn.esprit.weatherdataservice.service.WeatherObservationService;

@Tag(name = "Observations", description = "Observations météo : lecture USER, écriture ADMIN")
@RestController
@RequestMapping("/api/weather/observations")
public class WeatherObservationController {
    private final WeatherObservationService service;

    public WeatherObservationController(WeatherObservationService service) { this.service = service; }

    @Operation(summary = "Enregistrer une observation (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "503", description = "Service appelé indisponible")
    @PostMapping
    public ResponseEntity<WeatherObservationResponse> create(@Valid @RequestBody WeatherObservationRequest r) {
        var saved = service.create(r);
        return ResponseEntity.created(URI.create("/api/weather/observations/" + saved.id()))
                .body(WeatherObservationResponse.from(saved));
    }

    @Operation(summary = "Dernière observation d'une ville")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/latest")
    public WeatherObservationResponse latest(@RequestParam Long cityId) {
        return WeatherObservationResponse.from(service.latest(cityId));
    }

    @Operation(summary = "Observation enrichie avec sa ville (OpenFeign vers City-Favorites)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "503", description = "Service appelé indisponible")
    @GetMapping("/{id}/details")
    public ObservationDetails details(@PathVariable String id) {
        return service.details(id);
    }

    @Operation(summary = "Lire une observation")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public WeatherObservationResponse get(@PathVariable String id) {
        return WeatherObservationResponse.from(service.get(id));
    }

    @Operation(summary = "Rechercher les observations d'une ville, page par page")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @GetMapping
    public PagedModel<WeatherObservationResponse> search(
            @RequestParam Long cityId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(service.search(cityId, from, to, pageable)
                .map(WeatherObservationResponse::from));
    }

    @Operation(summary = "Modifier une observation (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "503", description = "Service appelé indisponible")
    @PutMapping("/{id}")
    public WeatherObservationResponse update(@PathVariable String id,
                                             @Valid @RequestBody WeatherObservationRequest r) {
        return WeatherObservationResponse.from(service.update(id, r));
    }

    @Operation(summary = "Supprimer une observation (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { service.delete(id); }
}