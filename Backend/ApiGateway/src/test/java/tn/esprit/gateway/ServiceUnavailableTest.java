package tn.esprit.gateway;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** Aucun service démarré : la Gateway doit répondre 503 (jamais 500), et 401 sans jeton. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "eureka.client.enabled=false", "AIR_QUALITY_URI=http://localhost:1"})
class ServiceUnavailableTest {

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void acceptToken() {
        when(jwtDecoder.decode(anyString())).thenReturn(
                Jwt.withTokenValue("jeton").header("alg", "none").subject("u1").build());
    }

    @Test
    void serviceAbsentFromEurekaReturns503() throws Exception {
        HttpResponse<String> response = get("/api/trips", true);
        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/problem+json");
        assertThat(response.body()).contains("\"status\":503");
    }

    @Test
    void refusedConnectionReturns503() throws Exception {
        assertThat(get("/api/air-quality", true).statusCode()).isEqualTo(503);
    }

    @Test
    void apiNeedsATokenButDocumentationDoesNot() throws Exception {
        assertThat(get("/api/trips", false).statusCode()).isEqualTo(401);
        assertThat(get("/swagger-ui/index.html", false).statusCode()).isEqualTo(200);
        assertThat(get("/v3/api-docs/swagger-config", false).body()).contains("/docs/trip-planner-service/v3/api-docs");
        // Publique, mais le service n'est pas démarré
        assertThat(get("/docs/trip-planner-service/v3/api-docs", false).statusCode()).isEqualTo(503);
    }

    private HttpResponse<String> get(String path, boolean token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token) {
            request.header("Authorization", "Bearer jeton");
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
