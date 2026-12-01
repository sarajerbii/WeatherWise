package tn.esprit.cityfavoritesservice.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.cityfavoritesservice.dto.FavoriteAliasRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteRequest;
import tn.esprit.cityfavoritesservice.dto.FavoriteResponse;
import tn.esprit.cityfavoritesservice.service.FavoriteService;

import java.net.URI;
import java.util.List;

/**
 * Favoris de l'utilisateur connecté.
 *
 * TEMPORAIRE : l'identifiant utilisateur est lu dans l'en-tête X-User-Id, tant que Keycloak n'est pas intégré.
 * Une fois la sécurité en place, il sera lu dans le JWT (claim "sub") et non plus envoyé par le client.
 */
@RestController
@RequestMapping("/api/cities/favorites")
public class FavoriteController {

    private static final String USER_HEADER = "X-User-Id";

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public List<FavoriteResponse> list(@RequestHeader(USER_HEADER) String userId) {
        return favoriteService.list(userId);
    }

    @PostMapping
    public ResponseEntity<FavoriteResponse> add(@RequestHeader(USER_HEADER) String userId,
                                                @Valid @RequestBody FavoriteRequest request) {
        FavoriteResponse created = favoriteService.add(userId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public FavoriteResponse updateAlias(@RequestHeader(USER_HEADER) String userId,
                                        @PathVariable Long id,
                                        @Valid @RequestBody FavoriteAliasRequest request) {
        return favoriteService.updateAlias(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@RequestHeader(USER_HEADER) String userId, @PathVariable Long id) {
        favoriteService.remove(userId, id);
    }
}
