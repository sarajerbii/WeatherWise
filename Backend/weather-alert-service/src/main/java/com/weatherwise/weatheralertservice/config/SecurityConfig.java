package com.weatherwise.weatheralertservice.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Weather-Alert-Service (Spring Boot 3.4) = serveur de ressources OAuth2.
 *
 *   /api/alerts/admin/** et /api/alerts/evaluate : ADMIN (supervision, declenchement de la detection)
 *   le reste de /api/alerts/**                    : USER ou ADMIN (regles, alertes, notifications)
 *
 * Ces regles remplacent l'en-tete provisoire X-User-Role. Dans les controleurs, l'identifiant de l'utilisateur
 * vient du jeton : @AuthenticationPrincipal Jwt jwt -> jwt.getSubject() (a la place de X-User-Id).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/h2-console/**").permitAll()                           // profil h2 uniquement
                .requestMatchers("/api/alerts/admin/**", "/api/alerts/evaluate").hasRole("ADMIN")
                .requestMatchers("/api/alerts/**").hasAnyRole("USER", "ADMIN")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRolesConverter())));
        return http.build();
    }

    /** Spring lit les droits dans « scope » par defaut ; Keycloak place les roles dans realm_access.roles. */
    @Bean
    public JwtAuthenticationConverter keycloakRolesConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            Collection<?> roles = realmAccess == null
                    ? List.of()
                    : (Collection<?>) realmAccess.getOrDefault("roles", List.of());
            return roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });
        return converter;
    }
}
