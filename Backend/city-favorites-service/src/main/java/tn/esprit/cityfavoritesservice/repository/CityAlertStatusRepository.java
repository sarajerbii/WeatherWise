package tn.esprit.cityfavoritesservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfavoritesservice.entity.CityAlertStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CityAlertStatusRepository extends JpaRepository<CityAlertStatus, Long> {

    Optional<CityAlertStatus> findByCityId(Long cityId);

    List<CityAlertStatus> findByCityIdIn(Collection<Long> cityIds);

    /** Ne supprime que si l'alerte resolue correspond a celle stockee (evite d'effacer une alerte plus recente). */
    void deleteByCityIdAndAlertId(Long cityId, Long alertId);
}
