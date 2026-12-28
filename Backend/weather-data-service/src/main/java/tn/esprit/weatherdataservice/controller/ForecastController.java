package tn.esprit.weatherdataservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.weatherdataservice.dto.ForecastRequest;
import tn.esprit.weatherdataservice.dto.ForecastResponse;
import tn.esprit.weatherdataservice.model.Granularity;
import tn.esprit.weatherdataservice.service.ForecastService;
@Tag(name = "Prévisions", description = "Prévisions horaires et journalières : lecture USER, écriture ADMIN")
@RestController
@RequestMapping("/api/weather/forecasts")
public class ForecastController {
    private final ForecastService service;

    public ForecastController(ForecastService service) { this.service = service; }

    @Operation(summary = "Enregistrer une prévision (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @PostMapping
    public ResponseEntity<ForecastResponse> create(@Valid @RequestBody ForecastRequest r) {
        var saved = service.create(r);
        return ResponseEntity.created(URI.create("/api/weather/forecasts/" + saved.id()))
                .body(ForecastResponse.from(saved));
    }

    @Operation(summary = "Lire une prévision")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public ForecastResponse get(@PathVariable String id) { return ForecastResponse.from(service.get(id)); }

    @Operation(summary = "Prévisions d'une ville sur une période")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @GetMapping
    public List<ForecastResponse> search(
            @RequestParam Long cityId,
            @RequestParam Granularity granularity,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return service.search(cityId, granularity, from, to).stream().map(ForecastResponse::from).toList();
    }

    @Operation(summary = "Modifier une prévision (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @PutMapping("/{id}")
    public ForecastResponse update(@PathVariable String id, @Valid @RequestBody ForecastRequest r) {
        return ForecastResponse.from(service.update(id, r));
    }

    @Operation(summary = "Supprimer une prévision (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { service.delete(id); }
}