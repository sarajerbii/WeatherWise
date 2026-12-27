package com.weatherwise.weatheralertservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Copie locale (cache) des preferences utilisateur synchronisee en asynchrone
 * via RabbitMQ (queue "preferences.updated" publiee par user-preferences-service).
 */
@Entity
@Table(name = "user_preferences_cache")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserPreferenceCache {

    @Id
    @Column(name = "user_id", length = 128)
    private String userId;

    @Column(name = "notifications_enabled", nullable = false)
    private boolean notificationsEnabled = true;

    @Column(name = "language", length = 16)
    private String language;

    @Column(name = "temperature_unit", length = 16)
    private String temperatureUnit;

    @Column(name = "wind_speed_unit", length = 16)
    private String windSpeedUnit;

    @Column(name = "notification_channel", length = 32)
    private String notificationChannel;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
