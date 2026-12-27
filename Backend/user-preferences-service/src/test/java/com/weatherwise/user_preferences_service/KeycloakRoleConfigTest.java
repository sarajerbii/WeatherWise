package com.weatherwise.user_preferences_service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakRoleConfigTest {

    private static final String CLIENT = "user-preferences-service";

    @Test
    void clientRoles_becomeSpringRoles() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of(CLIENT, Map.of("roles", List.of("admin", "user"))))
                .build();

        assertThat(KeycloakRoleConfig.extractRoles(jwt, CLIENT))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
    }

    @Test
    void tokenWithoutClientRoles_hasNoRole() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("x").build();

        assertThat(KeycloakRoleConfig.extractRoles(jwt, CLIENT)).isEmpty();
    }

    @Test
    void realmRoles_becomeSpringRoles() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("USER", "offline_access")))
                .build();

        assertThat(KeycloakRoleConfig.extractRoles(jwt, CLIENT))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_OFFLINE_ACCESS");
    }

    @Test
    void adminRealmRole_isRecognized() {
        // ADMIN est un role composite qui inclut USER : le token contient les deux
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("ADMIN", "USER")))
                .build();

        assertThat(KeycloakRoleConfig.extractRoles(jwt, CLIENT))
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_ADMIN", "ROLE_USER");
    }

    @Test
    void realmAndClientRoles_areMergedWithoutDuplicates() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("USER")))
                .claim("resource_access", Map.of(CLIENT, Map.of("roles", List.of("user", "admin"))))
                .build();

        assertThat(KeycloakRoleConfig.extractRoles(jwt, CLIENT))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }
}
