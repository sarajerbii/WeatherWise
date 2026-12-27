package tn.esprit.cityfavoritesservice.controller;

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

@RestController
@RequestMapping("/api/cities")
public class CityController {

    private final CityService cityService;

    public CityController(CityService cityService) {
        this.cityService = cityService;
    }

    // ---------- Lecture (contrat d'API) ----------

    @GetMapping(value = "/search", params = "name")
    public List<CityResponse> searchByName(@RequestParam @NotBlank String name) {
        return cityService.searchByName(name);
    }

    @GetMapping(value = "/search", params = {"lat", "lon"})
    public CityResponse searchByCoordinates(
            @RequestParam @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double lat,
            @RequestParam @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double lon) {
        return cityService.searchByCoordinates(lat, lon);
    }

    @GetMapping("/{id}")
    public CityResponse findById(@PathVariable Long id) {
        return cityService.findById(id);
    }

    // ---------- CRUD complémentaire (alimentation du référentiel) ----------

    @GetMapping
    public List<CityResponse> findAll() {
        return cityService.findAll();
    }

    @PostMapping
    public ResponseEntity<CityResponse> create(@Valid @RequestBody CityRequest request) {
        CityResponse created = cityService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public CityResponse update(@PathVariable Long id, @Valid @RequestBody CityRequest request) {
        return cityService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        cityService.delete(id);
    }
}
