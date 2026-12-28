package tn.esprit.cityfavoritesservice.controller;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.cityfavoritesservice.dto.FavoriteAliasRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteResponse;
import tn.esprit.cityfavoritesservice.dto.FavoriteWeatherResponse;
import tn.esprit.cityfavoritesservice.service.FavoriteService;

import java.net.URI;
import java.util.List;

/**
 * Favoris de l'utilisateur connecté.
 * L'identifiant vient du JWT Keycloak (claim "sub") ; les roles sont controles par SecurityConfig.
 */
@Tag(name = "Favoris", description = "Villes favorites de l'utilisateur connecté")
@RestController
@RequestMapping("/api/cities/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @Operation(summary = "Lister mes favoris, avec leur alerte active")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping
    public List<FavoriteResponse> list(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return favoriteService.list(jwt.getSubject());
    }

    /** GET /api/cities/favorites/weather : favoris + dernière météo connue (Weather-Data-Service). */
    @Operation(summary = "Mes favoris avec leur dernière météo (OpenFeign vers Weather-Data)")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping("/weather")
    public List<FavoriteWeatherResponse> listWithWeather(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return favoriteService.listWithWeather(jwt.getSubject());
    }

    @Operation(summary = "Ajouter un favori (publie favorite.added)")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec les données existantes")
    @PostMapping
    public ResponseEntity<FavoriteResponse> add(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody FavoriteRequest request) {
        FavoriteResponse created = favoriteService.add(jwt.getSubject(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Renommer un favori")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @PutMapping("/{id}")
    public FavoriteResponse updateAlias(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                        @PathVariable Long id,
                                        @Valid @RequestBody FavoriteAliasRequest request) {
        return favoriteService.updateAlias(jwt.getSubject(), id, request);
    }

    @Operation(summary = "Retirer un favori")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        favoriteService.remove(jwt.getSubject(), id);
    }
}
