package com.weatherwise.trip.repository;

import com.weatherwise.trip.entity.TripEnvironmentalData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TripEnvironmentalDataRepository extends JpaRepository<TripEnvironmentalData, Long> {
    Optional<TripEnvironmentalData> findByStopId(Long stopId);
}
