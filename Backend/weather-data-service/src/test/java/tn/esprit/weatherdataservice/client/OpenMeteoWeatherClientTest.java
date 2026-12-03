package tn.esprit.weatherdataservice.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tn.esprit.weatherdataservice.client.OpenMeteoWeatherClient.FetchedWeatherData;
import tn.esprit.weatherdataservice.model.Granularity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenMeteoWeatherClientTest {

    @Test
    void parsesCurrentHourlyAndDailyWeatherFromOpenMeteo() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        String json = """
                {
                  "current": {
                    "time": "2026-12-03T15:00",
                    "temperature_2m": 11.4,
                    "relative_humidity_2m": 78.0,
                    "surface_pressure": 1015.2,
                    "wind_speed_10m": 14.5,
                    "wind_direction_10m": 220.0,
                    "weather_code": 61
                  },
                  "hourly": {
                    "time": ["2026-12-03T15:00", "2026-12-03T16:00"],
                    "temperature_2m": [11.4, 10.9],
                    "precipitation_probability": [60.0, 40.0],
                    "precipitation": [1.2, 0.3],
                    "wind_speed_10m": [14.5, 12.0],
                    "weather_code": [61, 3]
                  },
                  "daily": {
                    "time": ["2026-12-03"],
                    "temperature_2m_min": [6.5],
                    "temperature_2m_max": [12.8],
                    "precipitation_probability_max": [70.0],
                    "precipitation_sum": [4.2],
                    "wind_speed_10m_max": [21.0],
                    "weather_code": [61]
                  }
                }
                """;

        server.expect(requestTo(containsString("latitude=48.85")))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        OpenMeteoWeatherClient client = new OpenMeteoWeatherClient(
                builder, "https://api.open-meteo.com/v1/forecast");

        FetchedWeatherData result = client.fetchWeatherAndForecasts(4L, 48.85, 2.35);

        server.verify();
        assertThat(result.observation()).isNotNull();
        assertThat(result.observation().cityId()).isEqualTo(4L);
        assertThat(result.observation().temperature()).isEqualTo(11.4);
        assertThat(result.observation().description()).isEqualTo("Pluie");

        assertThat(result.hourlyForecasts()).hasSize(2);
        assertThat(result.hourlyForecasts().get(0).period().granularity()).isEqualTo(Granularity.HOURLY);
        assertThat(result.hourlyForecasts().get(0).condition()).isEqualTo("Pluie");
        assertThat(result.hourlyForecasts().get(1).condition()).isEqualTo("Partiellement nuageux");

        assertThat(result.dailyForecasts()).hasSize(1);
        assertThat(result.dailyForecasts().get(0).period().granularity()).isEqualTo(Granularity.DAILY);
        assertThat(result.dailyForecasts().get(0).temperatureMin()).isEqualTo(6.5);
        assertThat(result.dailyForecasts().get(0).temperatureMax()).isEqualTo(12.8);
    }
}
