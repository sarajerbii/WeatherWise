package com.weatherwise.weatheralertservice.controller;

import com.weatherwise.weatheralertservice.dto.AlertRuleRequest;
import com.weatherwise.weatheralertservice.dto.AlertRuleResponse;
import com.weatherwise.weatheralertservice.service.AlertRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD des regles d'alerte. L'utilisateur vient du JWT Keycloak (claim "sub"). */
@RestController
@RequestMapping("/api/alerts/rules")
@RequiredArgsConstructor
public class AlertRuleController {

    private final AlertRuleService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertRuleResponse create(@Valid @RequestBody AlertRuleRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        return service.create(request, jwt.getSubject());
    }

    @GetMapping
    public List<AlertRuleResponse> findAll(@AuthenticationPrincipal Jwt jwt) {
        return service.findAll(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public AlertRuleResponse findById(@PathVariable Long id,
                                      @AuthenticationPrincipal Jwt jwt) {
        return service.findById(id, jwt.getSubject());
    }

    @PutMapping("/{id}")
    public AlertRuleResponse update(@PathVariable Long id,
                                    @Valid @RequestBody AlertRuleRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        return service.update(id, request, jwt.getSubject());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, jwt.getSubject());
    }
}
