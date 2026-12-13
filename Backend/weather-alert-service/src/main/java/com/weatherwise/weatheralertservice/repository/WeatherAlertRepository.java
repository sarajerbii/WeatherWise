package com.weatherwise.weatheralertservice.repository;

import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.model.WeatherAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface WeatherAlertRepository extends JpaRepository<WeatherAlert, Long> {

    List<WeatherAlert> findByRuleUserIdOrderByTriggeredAtDesc(String userId);

    List<WeatherAlert> findByRuleUserIdAndStatusOrderByTriggeredAtDesc(String userId, AlertStatus status);

    List<WeatherAlert> findAllByOrderByTriggeredAtDesc();

    boolean existsByRuleIdAndStatusAndExpiresAtAfter(Long ruleId, AlertStatus status, LocalDateTime now);

    @Query("""
            SELECT a FROM WeatherAlert a
            JOIN FETCH a.rule r
            WHERE LOWER(r.cityName) = LOWER(:cityName)
              AND a.status = :status
              AND (a.expiresAt IS NULL OR a.expiresAt > :now)
            ORDER BY a.triggeredAt DESC
            """)
    List<WeatherAlert> findActiveByCity(@Param("cityName") String cityName,
                                        @Param("status") AlertStatus status,
                                        @Param("now") LocalDateTime now);
}
