package com.weatherwise.airquality.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

// Ajoute le jeton DU SERVICE aux appels Feign.
// Nécessaire car le scheduler n'a aucun utilisateur connecté.
@Configuration
public class FeignSecurityConfig {

    @Bean
    public RequestInterceptor serviceTokenInterceptor(ClientRegistrationRepository registrations,
                                                      OAuth2AuthorizedClientService clients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
        return template -> {
            OAuth2AuthorizedClient client = manager.authorize(OAuth2AuthorizeRequest
                    .withClientRegistrationId("keycloak")
                    .principal("air-quality-service")
                    .build());
            if (client == null) {
                throw new IllegalStateException("Impossible d'obtenir un jeton Keycloak");
            }
            template.header("Authorization", "Bearer " + client.getAccessToken().getTokenValue());
        };
    }
}
