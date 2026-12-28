package com.weatherwise.user_preferences_service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // API REST sécurisée par token : pas de CSRF
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Actuator (santé pour Eureka) et page d'erreur
                        .requestMatchers("/actuator/**", "/error").permitAll()
                        // Documentation OpenAPI, lue par la Gateway
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // Guide Keycloak de l'équipe : /api/preferences/** exige le rôle USER
                        // (les rôles ADMIN et les comptes de service du realm incluent USER)
                        .requestMatchers("/api/preferences/**").hasRole("USER")
                        // Toutes les autres requêtes nécessitent un token
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
