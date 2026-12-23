package com.weatherwise.user_preferences_service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;


@Component("serviceAccess")
public class ServiceAccessChecker {

    private final Set<String> allowedServices;

    public ServiceAccessChecker(
            @Value("${app.security.allowed-services:weather-alert-service}") String allowedServices) {
        this.allowedServices = Arrays.stream(allowedServices.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toSet());
    }

    public boolean isAllowedService(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            String clientId = jwt.getClaimAsString("azp");
            return clientId != null && allowedServices.contains(clientId);
        }
        return false;
    }
}
