package com.weatherwise.weatheralertservice.config;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;

/**
 * Obtient et met en cache un jeton JWT technique (OAuth2 Client Credentials)
 * via le client Keycloak "weather-alert-service" pour les appels OpenFeign
 * executes en arriere-plan par @Scheduled (sans utilisateur connecte).
 *
 * Desactive automatiquement si KEYCLOAK_SERVICES_CLIENT_SECRET n'est pas defini.
 */
@Component
@Slf4j
public class ServiceTokenProvider {

    private static final long EXPIRY_SAFETY_MARGIN_SECONDS = 30;

    private final RestClient restClient;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;

    private volatile String cachedToken;
    private volatile Instant expiresAt = Instant.EPOCH;

    public ServiceTokenProvider(
            @Value("${app.keycloak.token-uri:http://localhost:8180/realms/weatherwise/protocol/openid-connect/token}") String tokenUri,
            @Value("${app.keycloak.client-id:weather-alert-service}") String clientId,
            @Value("${app.keycloak.client-secret:}") String clientSecret) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public String getAccessToken() {
        if (clientSecret == null || clientSecret.isBlank()) {
            return null;
        }
        Instant now = Instant.now();
        if (cachedToken != null && now.isBefore(expiresAt)) {
            return cachedToken;
        }
        synchronized (this) {
            now = Instant.now();
            if (cachedToken != null && now.isBefore(expiresAt)) {
                return cachedToken;
            }
            return fetchNewToken();
        }
    }

    private String fetchNewToken() {
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);

            JsonNode body = restClient.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);

            if (body == null || body.get("access_token") == null) {
                log.warn("Reponse Keycloak invalide pour le client '{}' (access_token absent).", clientId);
                return null;
            }

            String token = body.get("access_token").asText();
            long expiresIn = body.has("expires_in") ? body.get("expires_in").asLong(300) : 300;
            long ttl = Math.max(10, expiresIn - EXPIRY_SAFETY_MARGIN_SECONDS);
            this.cachedToken = token;
            this.expiresAt = Instant.now().plusSeconds(ttl);
            log.info("Jeton technique Keycloak '{}' obtenu (valide {} s).", clientId, expiresIn);
            return token;
        } catch (Exception e) {
            log.warn("Impossible d'obtenir un jeton technique Keycloak '{}' : {}", clientId, e.getMessage());
            return null;
        }
    }
}
