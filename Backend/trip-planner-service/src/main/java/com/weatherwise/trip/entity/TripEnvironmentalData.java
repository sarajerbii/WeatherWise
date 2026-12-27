package com.weatherwise.trip.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/** Dernière mesure de qualité de l'air reçue pour une étape. */
@Entity
@Table(name = "trip_environmental_data")
public class TripEnvironmentalData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** La base supprime la mesure quand l'étape est supprimée. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_stop_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private TripStop stop;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false)
    private Integer aqi;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false, length = 30)
    private String airRiskLevel;

    @Column(nullable = false)
    private LocalDateTime measuredAt;

    public TripEnvironmentalData() {}

    public Long getId() { return id; }
    public TripStop getStop() { return stop; }
    public void setStop(TripStop stop) { this.stop = stop; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public Integer getAqi() { return aqi; }
    public void setAqi(Integer aqi) { this.aqi = aqi; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getAirRiskLevel() { return airRiskLevel; }
    public void setAirRiskLevel(String airRiskLevel) { this.airRiskLevel = airRiskLevel; }
    public LocalDateTime getMeasuredAt() { return measuredAt; }
    public void setMeasuredAt(LocalDateTime measuredAt) { this.measuredAt = measuredAt; }
}
