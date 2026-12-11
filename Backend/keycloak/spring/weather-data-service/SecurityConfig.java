package tn.esprit.weatherdataservice.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Weather-Data-Service = serveur de ressources OAuth2 (atelier « Securisation d'un microservice »).
 * Les jetons JWT sont emis par Keycloak (realm weatherwise) ; les roles de realm USER / ADMIN
 * (claim realm_access.roles) sont convertis en ROLE_USER / ROLE_ADMIN.
 *
 *   consultation (GET)                 : USER ou ADMIN
 *   creation, modification, suppression : ADMIN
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
                .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()   // healthcheck Eureka
                .requestMatchers(HttpMethod.GET, "/api/weather/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/api/weather/**").hasRole("ADMIN")                     // POST, PUT, DELETE, refresh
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
