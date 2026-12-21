package tn.esprit.cityfavoritesservice.controller;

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
@RestController
@RequestMapping("/api/cities/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public List<FavoriteResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return favoriteService.list(jwt.getSubject());
    }

    /** GET /api/cities/favorites/weather : favoris + dernière météo connue (Weather-Data-Service). */
    @GetMapping("/weather")
    public List<FavoriteWeatherResponse> listWithWeather(@AuthenticationPrincipal Jwt jwt) {
        return favoriteService.listWithWeather(jwt.getSubject());
    }

    @PostMapping
    public ResponseEntity<FavoriteResponse> add(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody FavoriteRequest request) {
        FavoriteResponse created = favoriteService.add(jwt.getSubject(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public FavoriteResponse updateAlias(@AuthenticationPrincipal Jwt jwt,
                                        @PathVariable Long id,
                                        @Valid @RequestBody FavoriteAliasRequest request) {
        return favoriteService.updateAlias(jwt.getSubject(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        favoriteService.remove(jwt.getSubject(), id);
    }
}
