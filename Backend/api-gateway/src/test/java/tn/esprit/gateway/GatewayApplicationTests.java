package tn.esprit.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.config.GatewayProperties;
import org.springframework.cloud.gateway.route.RouteDefinition;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "eureka.client.enabled=false"
})
class GatewayApplicationTests {

    @Autowired
    private GatewayProperties gatewayProperties;

    @Test
    void contextLoads() {
        assertThat(gatewayProperties.getRoutes()).hasSize(9);
        assertThat(gatewayProperties.getRoutes())
                .extracting(RouteDefinition::getId)
                .containsExactly(
                        "weather-data-service",
                        "forecast-service",
                        "weather-alert-service",
                        "city-favorites-service",
                        "user-preferences-service",
                        "trip-planner-service",
                        "weather-insights-service",
                        "air-quality-service",
                        "air-quality-docs"
                );
        assertThat(gatewayProperties.getRoutes())
                .filteredOn(r -> !"weather-insights-service".equals(r.getId()))
                .allSatisfy(route -> assertThat(route.getUri().toString()).startsWith("lb://"));
    }

}
