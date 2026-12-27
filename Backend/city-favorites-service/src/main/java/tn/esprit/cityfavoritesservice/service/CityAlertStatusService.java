package tn.esprit.cityfavoritesservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfavoritesservice.entity.CityAlertStatus;
import tn.esprit.cityfavoritesservice.event.AlertEvent;
import tn.esprit.cityfavoritesservice.repository.CityAlertStatusRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Maintient {@code city_alert_status} a partir des evenements d'alerte et expose
 * les alertes actives (non expirees) pour l'enrichissement des favoris.
 */
@Service
@Transactional(readOnly = true)
public class CityAlertStatusService {

    private static final Logger log = LoggerFactory.getLogger(CityAlertStatusService.class);

    private final CityAlertStatusRepository repository;

    public CityAlertStatusService(CityAlertStatusRepository repository) {
        this.repository = repository;
    }

    /** Upsert : une seule ligne par ville, la derniere alerte recue remplace la precedente. */
    @Transactional
    public void recordTriggered(AlertEvent event) {
        if (event.cityId() == null) {
            log.warn("AlertEvent TRIGGERED ignore : cityId absent (alertId={})", event.alertId());
            return;
        }
        CityAlertStatus status = repository.findByCityId(event.cityId()).orElseGet(CityAlertStatus::new);
        status.setCityId(event.cityId());
        status.setAlertId(event.alertId());
        status.setSeverity(event.severity());
        status.setMessage(event.message());
        status.setExpiresAt(event.expiresAt());
        status.setUpdatedAt(LocalDateTime.now());
        repository.save(status);
        log.info("Alerte enregistree pour cityId={} (alertId={}, severity={})",
                event.cityId(), event.alertId(), event.severity());
    }

    /** Suppression seulement si l'alerte resolue est bien celle stockee pour la ville. */
    @Transactional
    public void resolveAlert(AlertEvent event) {
        if (event.cityId() == null || event.alertId() == null) {
            log.warn("AlertEvent RESOLVED ignore : cityId ou alertId absent");
            return;
        }
        repository.deleteByCityIdAndAlertId(event.cityId(), event.alertId());
        log.info("Alerte resolue pour cityId={} (alertId={})", event.cityId(), event.alertId());
    }

    /** Alertes actives (non expirees) indexees par cityId, pour un lot de villes. */
    public Map<Long, CityAlertStatus> findActiveByCityIds(Collection<Long> cityIds) {
        if (cityIds.isEmpty()) {
            return Map.of();
        }
        LocalDateTime now = LocalDateTime.now();
        List<CityAlertStatus> statuses = repository.findByCityIdIn(cityIds);
        return statuses.stream()
                .filter(s -> s.getExpiresAt() == null || s.getExpiresAt().isAfter(now))
                .collect(Collectors.toMap(CityAlertStatus::getCityId, Function.identity(), (a, b) -> a));
    }

    /** Alerte active pour une seule ville (null si absente ou expiree). */
    public CityAlertStatus findActiveForCity(Long cityId) {
        return repository.findByCityId(cityId)
                .filter(s -> s.getExpiresAt() == null || s.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElse(null);
    }
}
