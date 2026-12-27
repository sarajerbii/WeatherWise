package com.weatherwise.airquality.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

// Trace des événements déjà traités (idempotence) : évite de traiter 2 fois le même eventId
@Document(collection = "processed_events")
public class ProcessedEvent {

    @Id
    private String eventId;
    private Long cityId;
    private Instant processedAt;

    public ProcessedEvent() {
    }

    public ProcessedEvent(String eventId, Long cityId, Instant processedAt) {
        this.eventId = eventId;
        this.cityId = cityId;
        this.processedAt = processedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public Long getCityId() {
        return cityId;
    }

    public void setCityId(Long cityId) {
        this.cityId = cityId;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }
}
