package com.weatherwise.user_preferences_service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

@Configuration
public class KeycloakRoleConfig {

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter(
            @Value("${app.security.keycloak.client-id}") String clientId) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> extractRoles(jwt, clientId));
        return converter;
    }

    /** Rôles de realm + rôles du client, fusionnés sans doublon. */
    static Collection<GrantedAuthority> extractRoles(Jwt jwt, String clientId) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        authorities.addAll(toAuthorities(realmRoles(jwt)));
        authorities.addAll(toAuthorities(clientRoles(jwt, clientId)));
        return authorities;
    }

    private static Collection<?> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
            return roles;
        }
        return List.of();
    }

    private static Collection<?> clientRoles(Jwt jwt, String clientId) {
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess != null
                && resourceAccess.get(clientId) instanceof Map<?, ?> client
                && client.get("roles") instanceof Collection<?> roles) {
            return roles;
        }
        return List.of();
    }

    private static List<GrantedAuthority> toAuthorities(Collection<?> roles) {
        return roles.stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(
                        "ROLE_" + String.valueOf(role).toUpperCase(Locale.ROOT)))
                .toList();
    }
}
