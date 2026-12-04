package tn.esprit.cityfavoritesservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Etat de la derniere alerte meteo connue pour une ville, alimente par les evenements
 * RabbitMQ {@code alert.triggered} / {@code alert.resolved} publies par Weather-Alert-Service.
 * Une seule ligne par ville (cityId) : pas de cle etrangere vers alert_db, on echange seulement le cityId.
 */
@Entity
@Table(name = "city_alert_status",
        uniqueConstraints = @UniqueConstraint(name = "uk_city_alert_status_city", columnNames = "city_id"),
        indexes = @Index(name = "idx_city_alert_status_city", columnList = "city_id"))
public class CityAlertStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de la ville dans city (meme cle que city.id, pas de FK inter-base). */
    @Column(name = "city_id", nullable = false)
    private Long cityId;

    /** Alerte d'origine cote Weather-Alert-Service (alert_db), a titre informatif. */
    @Column(name = "alert_id", nullable = false)
    private Long alertId;

    @Column(nullable = false, length = 20)
    private String severity;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public CityAlertStatus() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCityId() { return cityId; }
    public void setCityId(Long cityId) { this.cityId = cityId; }
    public Long getAlertId() { return alertId; }
    public void setAlertId(Long alertId) { this.alertId = alertId; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
