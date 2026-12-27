package com.weatherwise.weatheralertservice.controller;

import com.weatherwise.weatheralertservice.config.SecurityConfig;
import com.weatherwise.weatheralertservice.dto.AlertRuleResponse;
import com.weatherwise.weatheralertservice.dto.EvaluateResponse;
import com.weatherwise.weatheralertservice.enums.ComparisonOperator;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.exception.GlobalExceptionHandler;
import com.weatherwise.weatheralertservice.service.AlertEvaluationService;
import com.weatherwise.weatheralertservice.service.AlertQueryService;
import com.weatherwise.weatheralertservice.service.AlertRuleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AlertRuleController.class, AlertController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AlertSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertRuleService ruleService;
    @MockitoBean
    private AlertQueryService queryService;
    @MockitoBean
    private AlertEvaluationService evaluationService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rules_withoutJwt_returns401() throws Exception {
        mockMvc.perform(get("/api/alerts/rules"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createRule_withUserJwt_passesSubAndJwtEmail() throws Exception {
        AlertRuleResponse response = new AlertRuleResponse(
                1L, "Chaleur Tunis", WeatherParameter.TEMPERATURE, ComparisonOperator.GREATER_THAN,
                35.0, Severity.WARNING, true, "Tunis", 1L, "amine@gmail.com", LocalDateTime.now());
        when(ruleService.create(any(), eq("amine-sub"), eq("amine@gmail.com"))).thenReturn(response);

        String json = """
                {
                  "name": "Chaleur Tunis",
                  "parameter": "TEMPERATURE",
                  "operator": "GREATER_THAN",
                  "threshold": 35,
                  "severity": "WARNING",
                  "cityName": "Tunis",
                  "cityId": 1,
                  "active": true
                }
                """;

        mockMvc.perform(post("/api/alerts/rules")
                        .with(jwt()
                                .jwt(j -> j.subject("amine-sub").claim("email", "amine@gmail.com"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notificationEmail").value("amine@gmail.com"));

        verify(ruleService).create(any(), eq("amine-sub"), eq("amine@gmail.com"));
    }

    @Test
    void createRule_whenSubMissing_fallsBackToPreferredUsername() throws Exception {
        AlertRuleResponse response = new AlertRuleResponse(
                2L, "Chaleur Tunis", WeatherParameter.TEMPERATURE, ComparisonOperator.GREATER_THAN,
                35.0, Severity.WARNING, true, "Tunis", 1L, "amine@weatherwise.local", LocalDateTime.now());
        when(ruleService.create(any(), eq("amine"), eq("amine@weatherwise.local"))).thenReturn(response);

        String json = """
                {
                  "name": "Chaleur Tunis",
                  "parameter": "TEMPERATURE",
                  "operator": "GREATER_THAN",
                  "threshold": 35,
                  "severity": "WARNING",
                  "cityName": "Tunis",
                  "cityId": 1,
                  "active": true
                }
                """;

        mockMvc.perform(post("/api/alerts/rules")
                        .with(jwt()
                                .jwt(j -> j.claims(c -> {
                                    c.remove("sub");
                                    c.put("preferred_username", "amine");
                                    c.put("email", "amine@weatherwise.local");
                                }))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notificationEmail").value("amine@weatherwise.local"));

        verify(ruleService).create(any(), eq("amine"), eq("amine@weatherwise.local"));
    }

    @Test
    void evaluate_withUserRole_returns403() throws Exception {
        String json = """
                {"cityName":"Tunis","parameter":"TEMPERATURE","value":39}
                """;

        mockMvc.perform(post("/api/alerts/evaluate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

    @Test
    void evaluate_withAdminRole_returns200() throws Exception {
        when(evaluationService.evaluate(any())).thenReturn(new EvaluateResponse(1, List.of(), 0));
        String json = """
                {"cityName":"Tunis","parameter":"TEMPERATURE","value":39}
                """;

        mockMvc.perform(post("/api/alerts/evaluate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }
}
