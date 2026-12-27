package tn.esprit.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** Le corps doit arriver avec Content-Length (runserver de Django ne lit pas le « chunked »). */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "eureka.client.enabled=false")
class ContentLengthForwardingTest {

    private static HttpServer insights;

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @DynamicPropertySource
    static void insightsUri(DynamicPropertyRegistry registry) throws IOException {
        insights = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        insights.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] answer = (exchange.getRequestHeaders().getFirst("Content-Length") + "|"
                    + exchange.getRequestHeaders().getFirst("Transfer-Encoding") + "|" + body)
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        insights.start();
        registry.add("WEATHER_INSIGHTS_URI", () -> "http://localhost:" + insights.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        insights.stop(0);
    }

    @Test
    void postBodyIsForwardedWithItsLength() throws Exception {
        when(jwtDecoder.decode(anyString())).thenReturn(
                Jwt.withTokenValue("jeton").header("alg", "none").subject("u1").build());
        String json = "{\"city\":\"Béja\",\"temperature\":18}";

        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/insights/analyze"))
                        .header("Authorization", "Bearer jeton")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json)).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .isEqualTo(json.getBytes(StandardCharsets.UTF_8).length + "|null|" + json);
    }
}
