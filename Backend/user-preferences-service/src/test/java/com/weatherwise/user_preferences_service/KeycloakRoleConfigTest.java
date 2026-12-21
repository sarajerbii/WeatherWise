package com.weatherwise.user_preferences_service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakRoleConfigTest {

    @Test
    void realmRoles_becomeSpringRoles() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("admin", "user")))
                .build();

        assertThat(KeycloakRoleConfig.extractRoles(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
    }

    @Test
    void tokenWithoutRealmRoles_hasNoRole() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("x").build();

        assertThat(KeycloakRoleConfig.extractRoles(jwt)).isEmpty();
    }
}
