package tn.esprit.cityfavoritesservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.cityfavoritesservice.service.CityAlertStatusService;

/**
 * Consomme les evenements {@code alert.triggered} / {@code alert.resolved} depuis la file
 * propre a City-Favorites-Service (binding {@code alert.*} sur l'exchange partage).
 */
@Component
public class AlertEventListener {

    private static final Logger log = LoggerFactory.getLogger(AlertEventListener.class);

    private final CityAlertStatusService alertStatusService;

    public AlertEventListener(CityAlertStatusService alertStatusService) {
        this.alertStatusService = alertStatusService;
    }

    @RabbitListener(queues = "${weatherwise.rabbitmq.queue.alert-events:city-favorites.alert-events.queue}")
    public void handleAlertEvent(AlertEvent event) {
        log.info("Reception AlertEvent (type={}, alertId={}, cityId={})",
                event.type(), event.alertId(), event.cityId());
        if (event.type() == null) {
            log.warn("AlertEvent ignore : eventType absent (alertId={})", event.alertId());
            return;
        }
        switch (event.type()) {
            case TRIGGERED -> alertStatusService.recordTriggered(event);
            case RESOLVED -> alertStatusService.resolveAlert(event);
        }
    }
}
