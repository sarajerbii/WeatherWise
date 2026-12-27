package tn.esprit.cityfavoritesservice.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.cityfavoritesservice.entity.City;

import java.util.List;

public interface CityRepository extends JpaRepository<City, Long> {

    List<City> findByNameContainingIgnoreCaseOrderByNameAsc(String name);

    boolean existsByNameIgnoreCaseAndCountryIgnoreCase(String name, String country);

    /** Villes situées dans un petit carré autour du point, triées de la plus proche à la plus éloignée. */
    @Query("""
            select c from City c
            where abs(c.latitude - :lat) <= :delta and abs(c.longitude - :lon) <= :delta
            order by ((c.latitude - :lat) * (c.latitude - :lat) + (c.longitude - :lon) * (c.longitude - :lon)) asc
            """)
    List<City> findNearest(@Param("lat") double lat,
                           @Param("lon") double lon,
                           @Param("delta") double delta,
                           Pageable pageable);
}
