package com.weatherwise.airquality.dto;

import com.weatherwise.airquality.entity.AirQualityIndex;
import com.weatherwise.airquality.entity.AirQualityObservation;
import com.weatherwise.airquality.entity.AqiCategory;
import com.weatherwise.airquality.entity.Pollutant;
import com.weatherwise.airquality.entity.PollutantType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Corps de POST et PUT : l'identifiant n'y figure pas, il est géré par le service
public record AirQualityRequest(
        @Schema(example = "1") @NotNull Long cityId,
        @Schema(example = "Tunis", description = "Facultatif : sert aux alertes et aux voyages") String cityName,
        @Schema(example = "2026-12-28T10:00:00") @NotNull LocalDateTime observedAt,
        @Schema(example = "Station Tunis centre") String source,
        @Schema(example = "12.5") @PositiveOrZero Double pollenLevel,
        @NotEmpty List<@Valid @NotNull PollutantRequest> pollutants,
        @NotNull @Valid IndexRequest airQualityIndex
) {

    public record PollutantRequest(
            @Schema(example = "PM2_5") @NotNull PollutantType type,
            @Schema(example = "18.4") @NotNull @PositiveOrZero Double value,
            @Schema(example = "µg/m³") String unit) {
    }

    public record IndexRequest(
            @Schema(example = "72") @NotNull @PositiveOrZero Integer aqiValue,
            @Schema(example = "MODERATE") AqiCategory category,
            @Schema(example = "PM2_5") PollutantType dominantPollutant) {
    }

    public AirQualityObservation toEntity() {
        AirQualityIndex index = new AirQualityIndex();
        index.setAqiValue(airQualityIndex.aqiValue());
        index.setCategory(airQualityIndex.category());
        index.setDominantPollutant(airQualityIndex.dominantPollutant());

        List<Pollutant> list = new ArrayList<>();
        pollutants.forEach(p -> list.add(new Pollutant(p.type(), p.value(), p.unit())));

        AirQualityObservation observation = new AirQualityObservation();
        observation.setCityId(cityId);
        observation.setCityName(cityName);
        observation.setObservedAt(observedAt);
        observation.setSource(source);
        observation.setPollenLevel(pollenLevel);
        observation.setPollutants(list);
        observation.setAirQualityIndex(index);
        return observation;
    }
}
