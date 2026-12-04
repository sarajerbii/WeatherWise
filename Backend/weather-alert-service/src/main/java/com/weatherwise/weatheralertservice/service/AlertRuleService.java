package com.weatherwise.weatheralertservice.service;

import com.weatherwise.weatheralertservice.dto.AlertRuleRequest;
import com.weatherwise.weatheralertservice.dto.AlertRuleResponse;
import com.weatherwise.weatheralertservice.exception.ForbiddenException;
import com.weatherwise.weatheralertservice.exception.ResourceNotFoundException;
import com.weatherwise.weatheralertservice.model.AlertRule;
import com.weatherwise.weatheralertservice.repository.AlertRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertRuleService {

    private final AlertRuleRepository repository;

    @Transactional
    public AlertRuleResponse create(AlertRuleRequest request, String userId) {
        AlertRule rule = new AlertRule();
        apply(rule, request);
        rule.setUserId(userId);
        return AlertRuleResponse.from(repository.save(rule));
    }

    @Transactional(readOnly = true)
    public List<AlertRuleResponse> findAll(String userId) {
        return repository.findByUserId(userId).stream().map(AlertRuleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AlertRuleResponse findById(Long id, String userId) {
        return AlertRuleResponse.from(getOwned(id, userId));
    }

    @Transactional
    public AlertRuleResponse update(Long id, AlertRuleRequest request, String userId) {
        AlertRule rule = getOwned(id, userId);
        apply(rule, request);
        return AlertRuleResponse.from(repository.save(rule));
    }

    @Transactional
    public void delete(Long id, String userId) {
        repository.delete(getOwned(id, userId));
    }

    private AlertRule getOwned(Long id, String userId) {
        AlertRule rule = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert rule " + id + " not found"));
        if (!rule.getUserId().equals(userId)) {
            throw new ForbiddenException("This rule belongs to another user");
        }
        return rule;
    }

    private void apply(AlertRule rule, AlertRuleRequest r) {
        rule.setName(r.name());
        rule.setParameter(r.parameter());
        rule.setOperator(r.operator());
        rule.setThreshold(r.threshold());
        rule.setSeverity(r.severity());
        rule.setCityName(r.cityName());
        rule.setCityId(r.cityId());
        rule.setNotificationEmail(r.notificationEmail());
        rule.setActive(r.active() == null || r.active());
    }
}
