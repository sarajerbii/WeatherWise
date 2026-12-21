package com.weatherwise.weatheralertservice.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Relaie le jeton JWT de l'utilisateur dans les appels OpenFeign vers les autres microservices.
 */
@Component
public class BearerTokenRelayInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken authentication) {
            template.header(HttpHeaders.AUTHORIZATION, "Bearer " + authentication.getToken().getTokenValue());
        }
    }
}
