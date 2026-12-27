package com.weatherwise.weatheralertservice.config;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Extrait l'identifiant utilisateur et l'e-mail depuis le jeton JWT Keycloak.
 * Utilise le claim "sub" en priorite, avec fallback sur "preferred_username"
 * (utile sous Keycloak 25 si le scope "basic" n'est pas attache au client).
 */
public final class JwtUserExtractor {

    private JwtUserExtractor() {
    }

    public static String userId(Jwt jwt) {
        if (jwt.getSubject() != null && !jwt.getSubject().isBlank()) {
            return jwt.getSubject();
        }
        String username = jwt.getClaimAsString("preferred_username");
        if (username != null && !username.isBlank()) {
            return username;
        }
        String email = jwt.getClaimAsString("email");
        if (email != null && !email.isBlank()) {
            return email;
        }
        throw new IllegalArgumentException("JWT missing user identity (sub / preferred_username)");
    }

    public static String email(Jwt jwt) {
        return jwt.getClaimAsString("email");
    }
}
