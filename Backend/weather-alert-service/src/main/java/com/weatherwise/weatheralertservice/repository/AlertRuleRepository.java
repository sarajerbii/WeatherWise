package com.weatherwise.weatheralertservice.repository;

import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import com.weatherwise.weatheralertservice.model.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {

    List<AlertRule> findByUserId(String userId);

    List<AlertRule> findByActiveTrue();

    List<AlertRule> findByActiveTrueAndParameterAndCityNameIgnoreCase(WeatherParameter parameter, String cityName);

    Optional<AlertRule> findFirstByActiveTrueAndCityId(Long cityId);
}
