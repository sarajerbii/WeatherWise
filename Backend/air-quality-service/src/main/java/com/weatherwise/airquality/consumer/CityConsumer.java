package com.weatherwise.airquality.consumer;

import com.weatherwise.airquality.config.RabbitMQConfig;
import com.weatherwise.airquality.service.AirQualityService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

// CONSOMMATEUR ASYNCHRONE : j'écoute la queue "cityQueue"
// Message attendu : l'identifiant de la ville ajoutée (ex : "1")
@Service
public class CityConsumer {

    private final AirQualityService service;

    public CityConsumer(AirQualityService service) {
        this.service = service;
    }

    @RabbitListener(queues = RabbitMQConfig.CITY_QUEUE)
    public void recevoirNouvelleVille(String message) {
        System.out.println("===========================");
        System.out.println("  NOUVELLE VILLE RECUE : " + message);
        System.out.println("===========================");

        try {
            Long cityId = Long.parseLong(message.trim());
            // récupère les coordonnées (appel synchrone) puis la qualité de l'air
            service.refreshForCity(cityId);
        } catch (Exception e) {
            // On attrape tout : sinon RabbitMQ renvoie le même message en boucle
            System.out.println("Message ignoré : " + e.getMessage());
        }
    }
}
