package com.weatherwise.trip.repository;

import com.weatherwise.trip.entity.TripStatus;
import com.weatherwise.trip.entity.TripStop;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TripStopRepository extends JpaRepository<TripStop, Long> {
    Optional<TripStop> findByIdAndTripId(Long id, Long tripId);

    /** Étapes non terminées d'une ville (sans tenir compte de la casse), pour les voyages aux statuts donnés. */
    @Query("""
            select s from TripStop s join fetch s.trip t
            where lower(trim(s.cityName)) = lower(:city)
              and s.departureDate >= :date
              and t.status in :statuses
            order by t.id, s.id
            """)
    List<TripStop> findConcernedStops(@Param("city") String city, @Param("date") LocalDate date,
                                      @Param("statuses") Collection<TripStatus> statuses);
}
