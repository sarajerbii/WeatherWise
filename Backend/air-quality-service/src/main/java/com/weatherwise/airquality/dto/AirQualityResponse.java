package com.weatherwise.airquality.dto;

import com.weatherwise.airquality.entity.AirQualityIndex;
import com.weatherwise.airquality.entity.AirQualityObservation;
import com.weatherwise.airquality.entity.AqiCategory;
import com.weatherwise.airquality.entity.Pollutant;
import com.weatherwise.airquality.entity.PollutantType;
import java.time.LocalDateTime;
import java.util.List;

// Réponse de l'API : même JSON qu'avant, mais séparé du document MongoDB
public record AirQualityResponse(
        String id,
        Long cityId,
        String cityName,
        LocalDateTime observedAt,
        String source,
        Double pollenLevel,
        List<PollutantResponse> pollutants,
        IndexResponse airQualityIndex
) {

    public record PollutantResponse(PollutantType type, Double value, String unit) {
    }

    public record IndexResponse(Integer aqiValue, AqiCategory category, PollutantType dominantPollutant) {
    }

    public static AirQualityResponse from(AirQualityObservation o) {
        List<Pollutant> pollutants = o.getPollutants() == null ? List.of() : o.getPollutants();
        AirQualityIndex index = o.getAirQualityIndex();
        return new AirQualityResponse(o.getId(), o.getCityId(), o.getCityName(), o.getObservedAt(), o.getSource(),
                o.getPollenLevel(),
                pollutants.stream().map(p -> new PollutantResponse(p.getType(), p.getValue(), p.getUnit())).toList(),
                index == null ? null
                        : new IndexResponse(index.getAqiValue(), index.getCategory(), index.getDominantPollutant()));
    }

    public static List<AirQualityResponse> from(List<AirQualityObservation> observations) {
        return observations.stream().map(AirQualityResponse::from).toList();
    }
}
