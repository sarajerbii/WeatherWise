package tn.esprit.cityfavoritesservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.cityfavoritesservice.dto.CityRequest;
import tn.esprit.cityfavoritesservice.dto.CityResponse;
import tn.esprit.cityfavoritesservice.service.CityService;

import java.net.URI;
import java.util.List;

@Tag(name = "Villes", description = "Référentiel des villes")
@RestController
@RequestMapping("/api/cities")
public class CityController {

    private final CityService cityService;

    public CityController(CityService cityService) {
        this.cityService = cityService;
    }

    // ---------- Lecture (contrat d'API) ----------

    @Operation(summary = "Rechercher des villes par nom")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @GetMapping(value = "/search", params = "name")
    public List<CityResponse> searchByName(@RequestParam @NotBlank String name) {
        return cityService.searchByName(name);
    }

    @Operation(summary = "Trouver une ville par ses coordonnées")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping(value = "/search", params = {"lat", "lon"})
    public CityResponse searchByCoordinates(
            @RequestParam @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double lat,
            @RequestParam @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double lon) {
        return cityService.searchByCoordinates(lat, lon);
    }

    @Operation(summary = "Lire une ville")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public CityResponse findById(@PathVariable Long id) {
        return cityService.findById(id);
    }

    // ---------- CRUD complémentaire (alimentation du référentiel) ----------

    @Operation(summary = "Lister les villes")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping
    public List<CityResponse> findAll() {
        return cityService.findAll();
    }

    @Operation(summary = "Ajouter une ville")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @PostMapping
    public ResponseEntity<CityResponse> create(@Valid @RequestBody CityRequest request) {
        CityResponse created = cityService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Modifier une ville")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @PutMapping("/{id}")
    public CityResponse update(@PathVariable Long id, @Valid @RequestBody CityRequest request) {
        return cityService.update(id, request);
    }

    @Operation(summary = "Supprimer une ville")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        cityService.delete(id);
    }
}
