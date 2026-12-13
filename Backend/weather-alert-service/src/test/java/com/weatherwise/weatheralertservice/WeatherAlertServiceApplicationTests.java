package com.weatherwise.weatheralertservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "app.scheduler.enabled=false"
})
@ActiveProfiles("h2")
class WeatherAlertServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
