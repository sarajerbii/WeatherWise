package tn.esprit.cityfavoritesservice.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Component;

/**
 * Ajoute un jeton Client Credentials (client « city-favorites-service ») aux appels Feign
 * vers les microservices proteges (weather-data-service). Le compte de service porte le
 * rôle USER, suffisant pour les endpoints GET.
 */
@Component
public class ServiceTokenFeignInterceptor implements RequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ServiceTokenFeignInterceptor.class);
    private static final String REGISTRATION_ID = "city-favorites-service";

    private final OAuth2AuthorizedClientManager authorizedClientManager;

    public ServiceTokenFeignInterceptor(OAuth2AuthorizedClientManager authorizedClientManager) {
        this.authorizedClientManager = authorizedClientManager;
    }

    @Override
    public void apply(RequestTemplate template) {
        try {
            OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
                    .withClientRegistrationId(REGISTRATION_ID)
                    .principal("city-favorites-service")
                    .build();
            OAuth2AuthorizedClient client = authorizedClientManager.authorize(authorizeRequest);
            if (client != null && client.getAccessToken() != null) {
                template.header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + client.getAccessToken().getTokenValue());
            }
        } catch (Exception ex) {
            log.warn("Jeton service indisponible pour l'appel Feign {} : {}",
                    template.method(), ex.getMessage());
        }
    }
}
