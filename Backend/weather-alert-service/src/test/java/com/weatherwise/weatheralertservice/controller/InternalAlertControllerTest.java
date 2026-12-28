package com.weatherwise.weatheralertservice.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import com.weatherwise.weatheralertservice.config.SecurityConfig;
import com.weatherwise.weatheralertservice.dto.InternalActiveAlertResponse;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.exception.GlobalExceptionHandler;
import com.weatherwise.weatheralertservice.service.AlertQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InternalAlertController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class InternalAlertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertQueryService queryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void activeAlertsForCity_withUserJwtReturnsExpectedFields() throws Exception {
        LocalDateTime expires = LocalDateTime.of(2026, 12, 10, 12, 0);
        when(queryService.findActiveForCity("Tunis")).thenReturn(List.of(
                new InternalActiveAlertResponse(
                        WeatherParameter.TEMPERATURE, Severity.WARNING, 38.5, 35.0, expires)
        ));

        mockMvc.perform(get("/api/alerts/internal/active").param("city", "Tunis").with(user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].parameter").value("TEMPERATURE"))
                .andExpect(jsonPath("$[0].severity").value("WARNING"))
                .andExpect(jsonPath("$[0].measuredValue").value(38.5))
                .andExpect(jsonPath("$[0].threshold").value(35.0))
                .andExpect(jsonPath("$[0].expiresAt").value("2026-12-10T12:00:00"));
    }

    @Test
    void activeAlertsForCity_returns400WhenCityIsBlank() throws Exception {
        when(queryService.findActiveForCity("  "))
                .thenThrow(new IllegalArgumentException("Query parameter 'city' must not be blank"));

        mockMvc.perform(get("/api/alerts/internal/active").param("city", "  ").with(user()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Query parameter 'city' must not be blank"));
    }

    @Test
    void activeAlertsForCity_withoutJwtReturns401() throws Exception {
        mockMvc.perform(get("/api/alerts/internal/active").param("city", "Tunis"))
                .andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor user() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }
}
