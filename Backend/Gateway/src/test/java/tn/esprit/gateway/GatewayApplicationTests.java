package tn.esprit.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.server.mvc.config.GatewayMvcProperties;
import org.springframework.cloud.gateway.server.mvc.config.RouteProperties;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "eureka.client.enabled=false"
})
class GatewayApplicationTests {

    @Autowired
    private GatewayMvcProperties gatewayMvcProperties;

    @Test
    void contextLoads() {
        assertThat(gatewayMvcProperties.getRoutes()).hasSize(7);
        assertThat(gatewayMvcProperties.getRoutes())
                .extracting(RouteProperties::getId)
                .containsExactly(
                        "weather-data-service",
                        "air-quality-service",
                        "weather-alert-service",
                        "city-favorites-service",
                        "user-preferences-service",
                        "trip-planner-service",
                        "weather-insights-service"
                );
        assertThat(gatewayMvcProperties.getRoutes())
                .filteredOn(r -> !"weather-insights-service".equals(r.getId()))
                .allSatisfy(route -> assertThat(route.getUri().toString()).startsWith("lb://"));
    }

}
