package com.weatherwise.weatheralertservice.repository;

import com.weatherwise.weatheralertservice.model.AlertNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertNotificationRepository extends JpaRepository<AlertNotification, Long> {

    List<AlertNotification> findByAlertRuleUserIdOrderByCreatedAtDesc(String userId);

    List<AlertNotification> findByAlertIdOrderByCreatedAtDesc(Long alertId);
}
