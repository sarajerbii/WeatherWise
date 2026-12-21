package com.weatherwise.weatheralertservice.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Ajoute l'en-tete Authorization Bearer aux appels OpenFeign :
 * 1) S'il y a un utilisateur authentifie dans la requete HTTP -> relaie son jeton JWT.
 * 2) Sinon (appel en arriere-plan par @Scheduled) -> utilise le jeton technique Keycloak "weatherwise-services"
 *    si KEYCLOAK_SERVICES_CLIENT_SECRET est configure.
 */
@Component
@RequiredArgsConstructor
public class BearerTokenRelayInterceptor implements RequestInterceptor {

    private final ServiceTokenProvider serviceTokenProvider;

    @Override
    public void apply(RequestTemplate template) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken authentication) {
            template.header(HttpHeaders.AUTHORIZATION, "Bearer " + authentication.getToken().getTokenValue());
            return;
        }
        String serviceToken = serviceTokenProvider.getAccessToken();
        if (serviceToken != null && !serviceToken.isBlank()) {
            template.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceToken);
        }
    }
}
