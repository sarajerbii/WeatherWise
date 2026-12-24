package com.weatherwise.common;   // a copier dans chaque service qui utilise OpenFeign, avec son propre package

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Relaie le jeton de l'utilisateur dans les appels OpenFeign entre microservices
 * (ex. Trip-Planner vers Weather-Data). Sans lui, l'appel recoit un 401 des que le service appele est protege.
 *
 * Valable pour un appel synchrone dans la requete HTTP d'origine. Un listener RabbitMQ n'a pas d'utilisateur :
 * il doit utiliser un jeton Client Credentials obtenu avec le client propre au service (ex. « weather-data-service »).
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
