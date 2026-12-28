package com.weatherwise.weatheralertservice.controller;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.weatherwise.weatheralertservice.config.JwtUserExtractor;
import com.weatherwise.weatheralertservice.dto.AlertRuleRequest;
import com.weatherwise.weatheralertservice.dto.AlertRuleResponse;
import com.weatherwise.weatheralertservice.service.AlertRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD des regles d'alerte.
 * L'identite (sub ou preferred_username) et l'e-mail par defaut viennent du jeton JWT Keycloak.
 */
@Tag(name = "Règles d'alerte", description = "Seuils définis par l'utilisateur connecté")
@RestController
@RequestMapping("/api/alerts/rules")
@RequiredArgsConstructor
public class AlertRuleController {

    private final AlertRuleService service;

    @Operation(summary = "Créer une règle")
    @ApiResponse(responseCode = "201", description = "Créé")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertRuleResponse create(@Valid @RequestBody AlertRuleRequest request,
                                    @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return service.create(request, JwtUserExtractor.userId(jwt), JwtUserExtractor.email(jwt));
    }

    @Operation(summary = "Lister mes règles")
    @ApiResponse(responseCode = "200", description = "Succès")
    @GetMapping
    public List<AlertRuleResponse> findAll(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return service.findAll(JwtUserExtractor.userId(jwt));
    }

    @Operation(summary = "Lire une règle")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public AlertRuleResponse findById(@PathVariable Long id,
                                      @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return service.findById(id, JwtUserExtractor.userId(jwt));
    }

    @Operation(summary = "Modifier une règle")
    @ApiResponse(responseCode = "200", description = "Succès")
    @ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @PutMapping("/{id}")
    public AlertRuleResponse update(@PathVariable Long id,
                                    @Valid @RequestBody AlertRuleRequest request,
                                    @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return service.update(id, request, JwtUserExtractor.userId(jwt), JwtUserExtractor.email(jwt));
    }

    @Operation(summary = "Supprimer une règle et ses alertes")
    @ApiResponse(responseCode = "204", description = "Supprimé, sans contenu")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, JwtUserExtractor.userId(jwt));
    }
}
