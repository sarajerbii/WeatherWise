package com.weatherwise.weatheralertservice.model;

import com.weatherwise.weatheralertservice.enums.ComparisonOperator;
import com.weatherwise.weatheralertservice.enums.Severity;
import com.weatherwise.weatheralertservice.enums.WeatherParameter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "alert_rules")
@Getter
@Setter
@NoArgsConstructor
public class AlertRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "weather_parameter", nullable = false)
    private WeatherParameter parameter;

    @Enumerated(EnumType.STRING)
    @Column(name = "comparison_operator", nullable = false)
    private ComparisonOperator operator;

    @Column(nullable = false)
    private Double threshold;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "city_name", nullable = false)
    private String cityName;

    // identifiant optionnel de la ville (utilise par le scheduler pour appeler weather-data et air-quality)
    @Column(name = "city_id")
    private Long cityId;

    // e-mail du destinataire des notifications (sera lu dans le JWT Keycloak plus tard)
    @Column(name = "notification_email")
    private String notificationEmail;

    // identifiant Keycloak (claim "sub") : pas de cle etrangere vers un autre service
    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "rule", cascade = CascadeType.REMOVE)
    private List<WeatherAlert> alerts = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
