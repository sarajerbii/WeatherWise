package tn.esprit.cityfavoritesservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "favorite_city",
        uniqueConstraints = @UniqueConstraint(name = "uk_favorite_user_city", columnNames = {"user_id", "city_id"}),
        indexes = @Index(name = "idx_favorite_user", columnList = "user_id"))
public class FavoriteCity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant Keycloak de l'utilisateur (claim "sub" du JWT). Pas de clé étrangère : l'utilisateur vit dans Keycloak. */
    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @Column(length = 100)
    private String alias;

    @Column(name = "added_at", nullable = false, updatable = false)
    private LocalDateTime addedAt;

    public FavoriteCity() {
    }

    public FavoriteCity(String userId, City city, String alias) {
        this.userId = userId;
        this.city = city;
        this.alias = alias;
    }

    @PrePersist
    void onCreate() {
        this.addedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public City getCity() { return city; }
    public void setCity(City city) { this.city = city; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public LocalDateTime getAddedAt() { return addedAt; }
}
