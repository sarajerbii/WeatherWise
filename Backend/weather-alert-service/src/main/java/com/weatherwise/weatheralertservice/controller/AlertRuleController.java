package com.weatherwise.weatheralertservice.controller;

import com.weatherwise.weatheralertservice.dto.AlertRuleRequest;
import com.weatherwise.weatheralertservice.dto.AlertRuleResponse;
import com.weatherwise.weatheralertservice.service.AlertRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD des regles d'alerte. L'utilisateur vient de l'en-tete X-User-Id (sera le "sub" du JWT Keycloak). */
@RestController
@RequestMapping("/api/alerts/rules")
@RequiredArgsConstructor
public class AlertRuleController {

    private final AlertRuleService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertRuleResponse create(@Valid @RequestBody AlertRuleRequest request,
                                    @RequestHeader(value = "X-User-Id", defaultValue = "demo-user") String userId) {
        return service.create(request, userId);
    }

    @GetMapping
    public List<AlertRuleResponse> findAll(
            @RequestHeader(value = "X-User-Id", defaultValue = "demo-user") String userId) {
        return service.findAll(userId);
    }

    @GetMapping("/{id}")
    public AlertRuleResponse findById(@PathVariable Long id,
                                      @RequestHeader(value = "X-User-Id", defaultValue = "demo-user") String userId) {
        return service.findById(id, userId);
    }

    @PutMapping("/{id}")
    public AlertRuleResponse update(@PathVariable Long id,
                                    @Valid @RequestBody AlertRuleRequest request,
                                    @RequestHeader(value = "X-User-Id", defaultValue = "demo-user") String userId) {
        return service.update(id, request, userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @RequestHeader(value = "X-User-Id", defaultValue = "demo-user") String userId) {
        service.delete(id, userId);
    }
}
