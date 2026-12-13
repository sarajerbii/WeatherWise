package com.weatherwise.airquality.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestConfig {

    private static final Logger log = LoggerFactory.getLogger(RestConfig.class);
    private static final String REGISTRATION_ID = "weatherwise-services";

    // @LoadBalanced : permet d'appeler un service par son NOM Eureka
    // ex : http://city-favorites-service/api/cities/1
    // L'intercepteur ajoute un jeton Client Credentials : city-favorites exige un JWT.
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate(OAuth2AuthorizedClientManager authorizedClientManager) {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getInterceptors().add(serviceTokenInterceptor(authorizedClientManager));
        return restTemplate;
    }

    private ClientHttpRequestInterceptor serviceTokenInterceptor(OAuth2AuthorizedClientManager manager) {
        return (request, body, execution) -> {
            try {
                OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
                        .withClientRegistrationId(REGISTRATION_ID)
                        .principal("air-quality-service")
                        .build();
                OAuth2AuthorizedClient client = manager.authorize(authorizeRequest);
                if (client != null && client.getAccessToken() != null) {
                    request.getHeaders().set(HttpHeaders.AUTHORIZATION,
                            "Bearer " + client.getAccessToken().getTokenValue());
                }
            } catch (Exception ex) {
                log.warn("Jeton service indisponible pour {} : {}", request.getURI(), ex.getMessage());
            }
            ClientHttpResponse response = execution.execute(request, body);
            return response;
        };
    }
}
