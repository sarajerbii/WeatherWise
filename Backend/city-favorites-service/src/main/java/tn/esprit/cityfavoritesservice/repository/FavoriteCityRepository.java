package tn.esprit.cityfavoritesservice.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfavoritesservice.entity.FavoriteCity;

import java.util.List;
import java.util.Optional;

public interface FavoriteCityRepository extends JpaRepository<FavoriteCity, Long> {

    @EntityGraph(attributePaths = "city")
    List<FavoriteCity> findByUserIdOrderByAddedAtDesc(String userId);

    @EntityGraph(attributePaths = "city")
    Optional<FavoriteCity> findByIdAndUserId(Long id, String userId);

    boolean existsByUserIdAndCityId(String userId, Long cityId);

    boolean existsByCityId(Long cityId);
}
