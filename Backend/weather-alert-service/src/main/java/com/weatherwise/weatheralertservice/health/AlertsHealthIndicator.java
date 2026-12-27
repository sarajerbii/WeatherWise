package com.weatherwise.weatheralertservice.health;

import com.weatherwise.weatheralertservice.repository.WeatherAlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/** Indicateur de santé personnalisé : visible dans /actuator/health sous "alerts". */
@Component
@RequiredArgsConstructor
public class AlertsHealthIndicator implements HealthIndicator {

    private final WeatherAlertRepository alertRepository;

    @Override
    public Health health() {
        try {
            return Health.up().withDetail("alertsInDatabase", alertRepository.count()).build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
