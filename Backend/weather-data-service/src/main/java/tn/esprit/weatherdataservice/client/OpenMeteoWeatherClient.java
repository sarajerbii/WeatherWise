package tn.esprit.weatherdataservice.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tn.esprit.weatherdataservice.model.Forecast;
import tn.esprit.weatherdataservice.model.ForecastPeriod;
import tn.esprit.weatherdataservice.model.Granularity;
import tn.esprit.weatherdataservice.model.WeatherObservation;

/**
 * Client HTTP vers l'API publique Open-Meteo (météo actuelle + prévisions horaires et journalières).
 */
@Component
public class OpenMeteoWeatherClient {

    private final RestClient restClient;
    private final String forecastUrl;

    @Autowired
    public OpenMeteoWeatherClient(
            ObjectProvider<RestClient.Builder> restClientBuilderProvider,
            @Value("${open-meteo.forecast-url:https://api.open-meteo.com/v1/forecast}") String forecastUrl) {
        this(restClientBuilderProvider.getIfAvailable(RestClient::builder), forecastUrl);
    }

    public OpenMeteoWeatherClient(RestClient.Builder restClientBuilder, String forecastUrl) {
        this.restClient = restClientBuilder.build();
        this.forecastUrl = forecastUrl;
    }

    public FetchedWeatherData fetchWeatherAndForecasts(Long cityId, double latitude, double longitude) {
        OpenMeteoResponse response = restClient.get()
                .uri(forecastUrl
                        + "?latitude={lat}&longitude={lon}"
                        + "&current=temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m,weather_code"
                        + "&hourly=temperature_2m,precipitation_probability,precipitation,wind_speed_10m,weather_code"
                        + "&daily=temperature_2m_min,temperature_2m_max,precipitation_probability_max,precipitation_sum,wind_speed_10m_max,weather_code"
                        + "&forecast_days=7&timezone=UTC", latitude, longitude)
                .retrieve()
                .body(OpenMeteoResponse.class);

        if (response == null) {
            throw new IllegalStateException("Réponse vide reçue d'Open-Meteo");
        }

        WeatherObservation observation = mapObservation(cityId, response.current());
        List<Forecast> hourlyForecasts = mapHourlyForecasts(cityId, response.hourly());
        List<Forecast> dailyForecasts = mapDailyForecasts(cityId, response.daily());
        return new FetchedWeatherData(observation, hourlyForecasts, dailyForecasts);
    }

    private WeatherObservation mapObservation(Long cityId, CurrentWeather current) {
        if (current == null || current.time() == null) {
            return null;
        }
        return new WeatherObservation(
                null,
                cityId,
                parseUtcDateTime(current.time()),
                current.temperature2m(),
                current.relativeHumidity2m(),
                current.surfacePressure(),
                current.windSpeed10m(),
                current.windDirection10m(),
                describeWmoCode(current.weatherCode())
        );
    }

    private List<Forecast> mapHourlyForecasts(Long cityId, HourlyWeather hourly) {
        List<Forecast> result = new ArrayList<>();
        if (hourly == null || hourly.time() == null) {
            return result;
        }
        int count = hourly.time().size();
        for (int i = 0; i < count; i++) {
            Instant start = parseUtcDateTime(hourly.time().get(i));
            Instant end = start.plus(1, ChronoUnit.HOURS);
            Double temp = valueAt(hourly.temperature2m(), i);
            if (temp == null) {
                continue;
            }
            result.add(new Forecast(
                    null,
                    cityId,
                    new ForecastPeriod(start, end, Granularity.HOURLY),
                    temp,
                    temp,
                    valueAt(hourly.precipitationProbability(), i),
                    valueAt(hourly.precipitation(), i),
                    valueAt(hourly.windSpeed10m(), i),
                    describeWmoCode(valueAt(hourly.weatherCode(), i))
            ));
        }
        return result;
    }

    private List<Forecast> mapDailyForecasts(Long cityId, DailyWeather daily) {
        List<Forecast> result = new ArrayList<>();
        if (daily == null || daily.time() == null) {
            return result;
        }
        int count = daily.time().size();
        for (int i = 0; i < count; i++) {
            Instant start = LocalDate.parse(daily.time().get(i)).atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant end = start.plus(1, ChronoUnit.DAYS);
            Double min = valueAt(daily.temperature2mMin(), i);
            Double max = valueAt(daily.temperature2mMax(), i);
            if (min == null || max == null) {
                continue;
            }
            result.add(new Forecast(
                    null,
                    cityId,
                    new ForecastPeriod(start, end, Granularity.DAILY),
                    min,
                    max,
                    valueAt(daily.precipitationProbabilityMax(), i),
                    valueAt(daily.precipitationSum(), i),
                    valueAt(daily.windSpeed10mMax(), i),
                    describeWmoCode(valueAt(daily.weatherCode(), i))
            ));
        }
        return result;
    }

    private static Instant parseUtcDateTime(String isoLocalDateTime) {
        return LocalDateTime.parse(isoLocalDateTime).toInstant(ZoneOffset.UTC);
    }

    private static <T> T valueAt(List<T> values, int index) {
        return values != null && index < values.size() ? values.get(index) : null;
    }

    static String describeWmoCode(Integer code) {
        if (code == null) {
            return "Indéterminé";
        }
        return switch (code) {
            case 0 -> "Ciel dégagé";
            case 1, 2, 3 -> "Partiellement nuageux";
            case 45, 48 -> "Brouillard";
            case 51, 53, 55, 56, 57 -> "Bruine";
            case 61, 63, 65, 66, 67 -> "Pluie";
            case 71, 73, 75, 77 -> "Neige";
            case 80, 81, 82 -> "Averses";
            case 85, 86 -> "Averses de neige";
            case 95, 96, 99 -> "Orage";
            default -> "Conditions variables (WMO " + code + ")";
        };
    }

    public record FetchedWeatherData(
            WeatherObservation observation,
            List<Forecast> hourlyForecasts,
            List<Forecast> dailyForecasts
    ) {}

    public record OpenMeteoResponse(
            CurrentWeather current,
            HourlyWeather hourly,
            DailyWeather daily
    ) {}

    public record CurrentWeather(
            String time,
            @JsonProperty("temperature_2m") Double temperature2m,
            @JsonProperty("relative_humidity_2m") Double relativeHumidity2m,
            @JsonProperty("surface_pressure") Double surfacePressure,
            @JsonProperty("wind_speed_10m") Double windSpeed10m,
            @JsonProperty("wind_direction_10m") Double windDirection10m,
            @JsonProperty("weather_code") Integer weatherCode
    ) {}

    public record HourlyWeather(
            List<String> time,
            @JsonProperty("temperature_2m") List<Double> temperature2m,
            @JsonProperty("precipitation_probability") List<Double> precipitationProbability,
            List<Double> precipitation,
            @JsonProperty("wind_speed_10m") List<Double> windSpeed10m,
            @JsonProperty("weather_code") List<Integer> weatherCode
    ) {}

    public record DailyWeather(
            List<String> time,
            @JsonProperty("temperature_2m_min") List<Double> temperature2mMin,
            @JsonProperty("temperature_2m_max") List<Double> temperature2mMax,
            @JsonProperty("precipitation_probability_max") List<Double> precipitationProbabilityMax,
            @JsonProperty("precipitation_sum") List<Double> precipitationSum,
            @JsonProperty("wind_speed_10m_max") List<Double> windSpeed10mMax,
            @JsonProperty("weather_code") List<Integer> weatherCode
    ) {}
}
