package tn.esprit.cityfavoritesservice.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.esprit.cityfavoritesservice.entity.City;
import tn.esprit.cityfavoritesservice.repository.CityRepository;

import java.util.List;

/** Insère quelques villes au premier démarrage (si la table est vide). À supprimer ou désactiver en production. */
@Component
public class DataLoader implements CommandLineRunner {

    private final CityRepository cityRepository;

    public DataLoader(CityRepository cityRepository) {
        this.cityRepository = cityRepository;
    }

    @Override
    public void run(String... args) {
        if (cityRepository.count() > 0) {
            return;
        }
        cityRepository.saveAll(List.of(
                new City("Tunis", "Tunisie", 36.8065, 10.1815, "Africa/Tunis"),
                new City("Sfax", "Tunisie", 34.7406, 10.7603, "Africa/Tunis"),
                new City("Sousse", "Tunisie", 35.8256, 10.6084, "Africa/Tunis"),
                new City("Paris", "France", 48.8566, 2.3522, "Europe/Paris"),
                new City("Rome", "Italie", 41.9028, 12.4964, "Europe/Rome")
        ));
    }
}
