package com.weatherwise.trip.service;

import com.weatherwise.trip.entity.Trip;
import com.weatherwise.trip.entity.TripEnvironmentalData;
import com.weatherwise.trip.entity.TripStop;
import com.weatherwise.trip.messaging.event.AirQualityUpdatedEvent;
import com.weatherwise.trip.repository.TripEnvironmentalDataRepository;
import com.weatherwise.trip.repository.TripStopRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripEnvironmentServiceTest {

    @Mock TripStopRepository stops;
    @Mock TripEnvironmentalDataRepository data;
    @InjectMocks TripEnvironmentService service;

    private final LocalDateTime now = LocalDateTime.parse("2026-12-26T10:30:00");
    private final AirQualityUpdatedEvent event =
            new AirQualityUpdatedEvent("AirQualityUpdated", "Tunis", 120, "Unhealthy", "MODERATE", now);

    private TripStop stop(long stopId, Trip trip) {
        TripStop stop = new TripStop();
        ReflectionTestUtils.setField(stop, "id", stopId);
        trip.addStop(stop);
        return stop;
    }

    private Trip trip(long id) {
        Trip trip = new Trip();
        ReflectionTestUtils.setField(trip, "id", id);
        return trip;
    }

    @Test
    void savesEveryStopAndPublishesOncePerTrip() {
        Trip trip = trip(1);
        when(stops.findConcernedStops(eq("Tunis"), any(), any()))
                .thenReturn(List.of(stop(10, trip), stop(11, trip)));

        assertThat(service.apply(event)).singleElement()
                .satisfies(e -> assertThat(e.tripId()).isEqualTo(1L));
        verify(data, org.mockito.Mockito.times(2)).save(any());
    }

    @Test
    void noMatchingTripMeansNothingSavedOrPublished() {
        when(stops.findConcernedStops(eq("Tunis"), any(), any())).thenReturn(List.of());

        assertThat(service.apply(event)).isEmpty();
        verify(data, never()).save(any());
    }

    @Test
    void olderMeasureIsIgnored() {
        when(stops.findConcernedStops(eq("Tunis"), any(), any())).thenReturn(List.of(stop(10, trip(1))));
        TripEnvironmentalData existing = new TripEnvironmentalData();
        existing.setCity("Tunis");
        existing.setMeasuredAt(now.plusHours(1));
        when(data.findByStopId(10L)).thenReturn(Optional.of(existing));

        assertThat(service.apply(event)).isEmpty();
        verify(data, never()).save(any());
    }
}
