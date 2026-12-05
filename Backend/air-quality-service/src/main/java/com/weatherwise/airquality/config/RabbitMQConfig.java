package com.weatherwise.airquality.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Queue dans laquelle JE PUBLIE (lue par le Weather-Alert-Service)
    public static final String AIR_QUALITY_QUEUE = "airQualityQueue";

    // Queue que JE LIS (alimentée par le City & Favorites-Service)
    public static final String CITY_QUEUE = "cityQueue";

    @Bean
    public Queue airQualityQueue() {
        return new Queue(AIR_QUALITY_QUEUE, true);
    }

    @Bean
    public Queue cityQueue() {
        return new Queue(CITY_QUEUE, true);
    }
}
