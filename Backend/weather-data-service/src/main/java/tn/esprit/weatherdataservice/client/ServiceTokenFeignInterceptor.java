package tn.esprit.weatherdataservice.client;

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
 * Ajoute un jeton Client Credentials (client « weatherwise-services ») aux appels Feign
 * vers les microservices proteges (city-favorites-service). Utilise depuis les listeners
 * RabbitMQ, qui s'executent sans contexte utilisateur : il n'y a donc pas de JWT a relayer.
 * Si Keycloak est indisponible, l'appel part sans jeton et le repli sur les donnees de
 * l'evenement prend le relais.
 */
@Component
public class ServiceTokenFeignInterceptor implements RequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ServiceTokenFeignInterceptor.class);
    private static final String REGISTRATION_ID = "weatherwise-services";

    private final OAuth2AuthorizedClientManager authorizedClientManager;

    public ServiceTokenFeignInterceptor(OAuth2AuthorizedClientManager authorizedClientManager) {
        this.authorizedClientManager = authorizedClientManager;
    }

    @Override
    public void apply(RequestTemplate template) {
        try {
            OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
                    .withClientRegistrationId(REGISTRATION_ID)
                    .principal("weather-data-service")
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
