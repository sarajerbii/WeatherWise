package com.weatherwise.user_preferences_service.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation OpenAPI, consultée depuis la Gateway : http://localhost:8088/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("WeatherWise - User-Preferences-Service")
                        .description("Préférences de l'utilisateur : unités, langue, notifications, ville par défaut (MySQL)")
                        .version("1.0.0"))
                // Adresse relative : « Try it out » passe par la Gateway, jamais par le port du service
                .servers(List.of(new Server().url("/").description("API Gateway")))
                .components(new Components()
                        .addSecuritySchemes(BEARER, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                                .description("Jeton d'accès Keycloak (realm weatherwise)"))
                        .addSchemas("Erreur", problemDetail()))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /** Complète chaque endpoint : 401 et 403 partout, format Problem Details pour les autres erreurs. */
    @Bean
    OpenApiCustomizer errorResponses() {
        return api -> api.getPaths().values().stream()
                .flatMap(path -> path.readOperations().stream())
                .forEach(operation -> {
                    var responses = operation.getResponses();
                    responses.forEach((code, response) -> {
                        if (code.startsWith("4") || code.startsWith("5")) {
                            response.setContent(new Content().addMediaType("application/problem+json",
                                    new MediaType().schema(new Schema<>().$ref("#/components/schemas/Erreur"))));
                        }
                    });
                    responses.putIfAbsent("401", new ApiResponse().description("Jeton absent, invalide ou expiré"));
                    responses.putIfAbsent("403", new ApiResponse().description("Rôle insuffisant"));
                });
    }

    /** Corps des erreurs (RFC 9457). */
    private static Schema<?> problemDetail() {
        return new ObjectSchema().description("Problem Details (RFC 9457)")
                .addProperty("title", new StringSchema().example("Not Found"))
                .addProperty("status", new IntegerSchema().example(404))
                .addProperty("detail", new StringSchema().example("Ressource introuvable"))
                .addProperty("instance", new StringSchema().example("/api/..."));
    }
}
