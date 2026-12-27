package com.weatherwise.user_preferences_service.entity;

import com.weatherwise.user_preferences_service.enums.Language;
import com.weatherwise.user_preferences_service.enums.TemperatureUnit;
import com.weatherwise.user_preferences_service.enums.WindSpeedUnit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;


@Entity
@Table(
        name = "user_preferences",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_preferences_user_id", columnNames = "user_id")
)
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant Keycloak de l'utilisateur (claim "sub"). */
    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "temperature_unit", nullable = false, length = 20)
    private TemperatureUnit temperatureUnit;

    @Enumerated(EnumType.STRING)
    @Column(name = "wind_speed_unit", nullable = false, length = 20)
    private WindSpeedUnit windSpeedUnit;

    @Enumerated(EnumType.STRING)
    @Column(name = "language", nullable = false, length = 10)
    private Language language;

    @Column(name = "notifications_enabled", nullable = false)
    private boolean notificationsEnabled;

    /** Ville par défaut choisie par l'utilisateur (identifiant dans City & Favorites), facultative. */
    @Column(name = "default_city_id")
    private Long defaultCityId;

    protected UserPreference() {
        // requis par JPA
    }

    /** Profil par défaut, créé à la première connexion de l'utilisateur. */
    public static UserPreference defaultsFor(String userId) {
        UserPreference p = new UserPreference();
        p.userId = userId;
        p.temperatureUnit = TemperatureUnit.CELSIUS;
        p.windSpeedUnit = WindSpeedUnit.KM_H;
        p.language = Language.FR;
        p.notificationsEnabled = true;
        return p;
    }

    public Long getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public TemperatureUnit getTemperatureUnit() {
        return temperatureUnit;
    }

    public void setTemperatureUnit(TemperatureUnit temperatureUnit) {
        this.temperatureUnit = temperatureUnit;
    }

    public WindSpeedUnit getWindSpeedUnit() {
        return windSpeedUnit;
    }

    public void setWindSpeedUnit(WindSpeedUnit windSpeedUnit) {
        this.windSpeedUnit = windSpeedUnit;
    }

    public Language getLanguage() {
        return language;
    }

    public void setLanguage(Language language) {
        this.language = language;
    }

    public boolean isNotificationsEnabled() {
        return notificationsEnabled;
    }

    public void setNotificationsEnabled(boolean notificationsEnabled) {
        this.notificationsEnabled = notificationsEnabled;
    }

    public Long getDefaultCityId() {
        return defaultCityId;
    }

    public void setDefaultCityId(Long defaultCityId) {
        this.defaultCityId = defaultCityId;
    }
}
