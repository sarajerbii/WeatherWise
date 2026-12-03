package tn.esprit.weatherdataservice.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Trace les événements déjà consommés afin de garantir l'idempotence via {@code eventId}.
 */
@Document(collection = "processed_events")
public record ProcessedEvent(
        @Id String eventId,
        String eventType,
        Long cityId,
        Instant processedAt
) {}
