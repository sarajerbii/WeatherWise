package com.weatherwise.weatheralertservice.model;

import com.weatherwise.weatheralertservice.enums.AlertStatus;
import com.weatherwise.weatheralertservice.enums.Severity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "weather_alerts")
@Getter
@Setter
@NoArgsConstructor
public class WeatherAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "rule_id")
    private AlertRule rule;

    @Column(name = "triggered_at", nullable = false)
    private LocalDateTime triggeredAt;

    @Column(name = "measured_value", nullable = false)
    private Double measuredValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus status;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @OneToMany(mappedBy = "alert", cascade = CascadeType.REMOVE)
    private List<AlertNotification> notifications = new ArrayList<>();
}
