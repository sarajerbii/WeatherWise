package com.weatherwise.weatheralertservice.repository;

import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface WeatherAlertRepository extends JpaRepository<WeatherAlert, Long> {

    List<WeatherAlert> findByRuleUserIdOrderByTriggeredAtDesc(String userId);

    List<WeatherAlert> findByRuleUserIdAndStatusOrderByTriggeredAtDesc(String userId, AlertStatus status);

    List<WeatherAlert> findAllByOrderByTriggeredAtDesc();

    boolean existsByRuleIdAndStatusAndExpiresAtAfter(Long ruleId, AlertStatus status, LocalDateTime now);
}
