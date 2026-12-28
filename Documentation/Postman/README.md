# Tests Postman : communication synchrone et asynchrone

- `WeatherWise-Communication.postman_collection.json` : les scénarios (93 requêtes, avec vérifications automatiques).
- `WeatherWise-Docker.postman_environment.json` : environnement pour la pile Docker (cas normal).
- `WeatherWise-Local.postman_environment.json` : environnement pour des services lancés un par un sur le PC.

**Avec Docker**, la partie 1 est inutile : démarrer la pile (`Backend/DOCKER.md`), choisir l'environnement **WeatherWise - Docker**, puis remplir `gatewaySecret` (console Keycloak), `userPassword`, `adminPassword` et `rabbitPassword` (valeurs de `Backend/.env`).

## 1. Avant de commencer (sans Docker)

1. Démarrer MySQL, PostgreSQL, MongoDB, RabbitMQ et Keycloak.
2. Démarrer Eureka, puis tous les microservices et la Gateway. **Attendre 1 minute** : chaque service doit voir les autres dans Eureka (sinon erreurs 503).
3. Définir ces variables dans les configurations de lancement :

| Service | Variable | Client Keycloak |
|---|---|---|
| air-quality | `KEYCLOAK_CLIENT_SECRET` | `weatherwise-services` |
| city-favorites | `CITY_FAVORITES_SERVICE_SECRET` | `city-favorites-service` |
| weather-alert | `KEYCLOAK_SERVICES_CLIENT_SECRET` | `weather-alert-service` |
| user-preferences | `DB_PASSWORD` | (mot de passe MySQL) |

4. weather-insights : lancer Django **et** `python manage.py consume_trip_events`. Sans Django, mettre `insightsActif` à `false`.
5. Une connexion Internet est nécessaire (Open-Meteo).

## 2. Dans Postman

1. **Import** : choisir les deux fichiers.
2. Sélectionner l'environnement voulu et remplir :
   - `gatewaySecret` : Keycloak > realm `weatherwise` > Clients > `gateway` > Credentials ;
   - `userUsername` / `userPassword` : un utilisateur avec le rôle USER **sans** ADMIN ;
   - `adminUsername` / `adminPassword` : un utilisateur avec le rôle ADMIN.
3. Lancer dans l'ordre 0 → 4 : requête par requête, ou tout d'un coup avec **Run collection** (3 à 4 minutes).

En cas de 401, le jeton a expiré : relancer les deux requêtes « Jeton » de la rubrique 0.
Ne pas partager l'environnement rempli : il contient des mots de passe.

## 3. Scénarios synchrones (OpenFeign)

| | Consumer (appelle) | Producer (répond) | Preuve |
|---|---|---|---|
| S1 | weather-data | city-favorites | ville inconnue : 404 |
| S2 | city-favorites | weather-data | météo dans les favoris |
| S3 | air-quality | city-favorites | nom et coordonnées récupérés |
| S4 | user-preferences | city-favorites | ville non favorite : 409 |
| S5 | trip-planner | city-favorites, weather-data, weather-alert, air-quality, weather-insights | résumé complet du voyage |
| S6 | weather-alert | air-quality, weather-data | alertes de la tâche planifiée (attente 75 s) |

## 4. Scénarios asynchrones (RabbitMQ)

| | Message | Producer | Consumer | Preuve |
|---|---|---|---|---|
| A1 | `favorite.added` | city-favorites | weather-data, air-quality, user-preferences | données créées dans les trois |
| A2 | `weather.updated` | weather-data | weather-alert | alerte à 45 °C |
| A3 | `alert.triggered` | weather-alert | city-favorites | alerte visible dans les favoris |
| A4 | `alert.resolved` | weather-alert | city-favorites | alerte retirée |
| A5 | `airquality.degraded` | air-quality | weather-alert | alerte AQI 160 |
| A6 | `air.quality.updated` | air-quality | trip-planner | message republié pour le voyage |
| A6 | `trip.environment.updated` | trip-planner | weather-insights | conseil santé |
| A7 | `preferences.updated` | user-preferences | weather-alert | notifications coupées |
| A8 | message invalide | (manuel) | trip-planner | rangé dans la file d'erreurs |

**File espion** : la rubrique 0 crée la file `postman.espion`, qui reçoit une copie des messages. Les requêtes « ESPION » y montrent ce que le producer a publié, sans rien retirer aux vrais consommateurs. A7 passe directement par sa file : sa preuve est l'effet chez weather-alert.

## 5. Ce qui reste après le nettoyage

La rubrique 4 supprime les villes, favoris, règles, alertes, voyages et mesures de test. Il reste :
- les prévisions mises en cache pour la ville de test (weather-data) ;
- une ligne de préférences pour l'utilisateur fictif `postman-…` ;
- un message dans `trip-planner-air-quality-errors` (A8) ;
- la ville par défaut de votre utilisateur, remplacée par la ville de test (S4).
