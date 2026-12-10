package com.weatherwise.weatheralertservice.controller;

import com.weatherwise.weatheralertservice.dto.InternalActiveAlertResponse;
import com.weatherwise.weatheralertservice.service.AlertQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints internes (inter-services) sans en-tete X-User-Id.
 * Consomme en synchrone par Trip-Planner-Service.
 */
@RestController
@RequestMapping("/api/alerts/internal")
@RequiredArgsConstructor
@Tag(name = "Internal - Trip Planner", description = "API interne inter-services (aucun en-tete X-User-Id requis)")
public class InternalAlertController {

    private final AlertQueryService queryService;

    @Operation(
            summary = "Lister les alertes actives d'une ville",
            description = "Retourne uniquement les alertes ACTIVE (non expirees) pour la ville demandee. "
                    + "Utilise en synchrone par Trip-Planner-Service pour evaluer le risque meteo d'une etape."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des alertes actives (vide si aucune)"),
            @ApiResponse(responseCode = "400", description = "Parametre 'city' manquant ou vide")
    })
    @GetMapping("/active")
    public List<InternalActiveAlertResponse> activeAlertsForCity(
            @Parameter(description = "Nom de la ville (insensible a la casse)", example = "Tunis", required = true)
            @RequestParam("city") String city) {
        return queryService.findActiveForCity(city);
    }
}
