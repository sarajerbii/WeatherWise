package com.weatherwise.user_preferences_service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class ServiceAccessCheckerTest {

    private final ServiceAccessChecker checker =
            new ServiceAccessChecker("weather-alert-service, trip-planner-service");

    private static JwtAuthenticationToken tokenOf(String clientId) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("azp", clientId).build();
        return new JwtAuthenticationToken(jwt);
    }

    @Test
    void allowedService_isAccepted() {
        assertThat(checker.isAllowedService(tokenOf("weather-alert-service"))).isTrue();
    }

    @Test
    void secondAllowedService_isAcceptedDespiteSpacesInTheConfiguration() {
        assertThat(checker.isAllowedService(tokenOf("trip-planner-service"))).isTrue();
    }

    @Test
    void otherClient_isRefused() {
        assertThat(checker.isAllowedService(tokenOf("gateway"))).isFalse();
    }

    @Test
    void tokenWithoutAuthorizedParty_isRefused() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("someone").build();

        assertThat(checker.isAllowedService(new JwtAuthenticationToken(jwt))).isFalse();
    }

    @Test
    void noAuthentication_isRefused() {
        assertThat(checker.isAllowedService(null)).isFalse();
    }
}
