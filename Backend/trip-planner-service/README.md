# Trip-Planner-Service — WeatherWise

Microservice de planification de voyages selon la météo (Java 17, Spring Boot 3.3, Spring Data JPA, PostgreSQL `planner_db`, port **8086**).
Sécurisé par Keycloak (resource server JWT, realm `weatherwise`).

## Fonctionnalités
- CRUD des voyages d'un utilisateur (titre, description, dates, statut)
- CRUD des étapes d'un voyage (ville, date d'arrivée, date de départ)
- Résumé météo et **niveau de risque** (LOW / MODERATE / HIGH) par étape, via le Weather-Data-Service
- Recommandations par étape via le Weather-Insights-Service (Django)
- Un voyage n'est accessible que par son propriétaire (claim `sub` du JWT) ; sinon 404

## Lancer
```bash
# 1. PostgreSQL
docker compose up -d postgres
# 2. Service
mvn spring-boot:run
# Tests unitaires
mvn test
```
Swagger UI : http://localhost:8086/swagger-ui.html

## Endpoints (rôle USER ou ADMIN)
| Méthode | URL | Description |
|---|---|---|
| POST | `/api/trips` | Créer un voyage |
| GET | `/api/trips` | Lister mes voyages |
| GET | `/api/trips/{id}` | Détail d'un voyage (avec étapes et risque global) |
| PUT | `/api/trips/{id}` | Modifier un voyage |
| DELETE | `/api/trips/{id}` | Supprimer un voyage |
| POST | `/api/trips/{id}/stops` | Ajouter une étape |
| GET | `/api/trips/{id}/stops` | Lister les étapes |
| GET | `/api/trips/{id}/stops/{stopId}` | Détail d'une étape |
| PUT | `/api/trips/{id}/stops/{stopId}` | Modifier une étape |
| DELETE | `/api/trips/{id}/stops/{stopId}` | Supprimer une étape |
| GET | `/api/trips/{id}/weather` | Mettre à jour/consulter météo et risque par étape |
| GET | `/api/trips/{id}/recommendations` | Recommandations par étape |

Via la passerelle : `http://localhost:8080/api/trips/**` (route déjà prévue dans le rapport).

## Règles de gestion
- `endDate >= startDate` pour un voyage ; `departureDate >= arrivalDate` pour une étape
- Les dates d'une étape doivent être comprises dans la période du voyage
- Modifier un voyage est refusé si une étape sortirait de la nouvelle période
- Modifier une étape réinitialise son résumé météo et son risque
- Niveau de risque : seuils configurables dans `application.yml` (`weatherwise.risk.*`)

## Contrats supposés avec les autres services (à aligner avec l'équipe)
**Weather-Data-Service** : `GET /api/weather/forecast?city=&from=&to=&granularity=DAILY` →
```json
[{ "temperatureMin": 12.0, "temperatureMax": 19.5, "precipitationProbability": 40.0,
   "precipitationAmount": 2.1, "windSpeed": 28.0, "condition": "Nuageux" }]
```
**Weather-Insights-Service** : `POST /api/insights/recommendations` avec
`{ "city", "temperature", "windSpeed", "precipitationProbability" }` →
```json
{ "comfortIndex": 7.5, "riskLevel": "LOW",
  "recommendations": [{ "category": "UMBRELLA", "message": "Prévoir un parapluie" }] }
```
Si l'un des services est indisponible, l'endpoint répond quand même (200) avec `forecastAvailable=false` et un message,
sans faire échouer tout le voyage. Les champs inconnus sont ignorés ; adapter `WeatherDataClient`, `InsightsClient`
et `ForecastDto` si le format réel diffère.

## Structure
```
src/main/java/com/weatherwise/trip/
  config/      SecurityConfig, OpenApiConfig, AppProperties
  controller/  TripController, TripStopController
  service/     TripService, TripStopService, TripWeatherService, RiskCalculator, TripMapper
  client/      WeatherDataClient, InsightsClient
  entity/      Trip, TripStop, TripStatus, RiskLevel
  repository/  TripRepository, TripStopRepository
  dto/ exception/
```
Branche Git : `feature/trip-planner-service`.

## Communication asynchrone (RabbitMQ)

`Air-Quality → [air.quality.updated] → trip-planner-air-quality-queue → Trip-Planner → [trip.environment.updated] → weather-insights-trip-queue → Weather-Insights`

- Exchange `direct` : `weatherwise.environment.exchange`. Connexion : `localhost:5672`, `guest/guest` (variables `RABBITMQ_*`).
- Voyages concernés : statut PLANNED ou ONGOING, étape dans la ville (casse ignorée), départ à partir de la date de la mesure.
- Un événement publié par voyage concerné ; mesure enregistrée par étape dans la table `trip_environmental_data`.
- Messages invalides, ou en échec après 3 essais : queue `trip-planner-air-quality-errors`.
- Livraison « au moins une fois » : Weather-Insights doit tolérer un doublon.

### Lancer et tester
```powershell
docker compose up -d postgres      # ou votre PostgreSQL local, base planner_db
mvn clean test
mvn test "-Drabbit.it=true"        # avec RabbitMQ démarré
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```
1. Créer un voyage puis une étape à Tunis (profil dev : aucun jeton requis) :
```powershell
$t = Invoke-RestMethod -Method Post http://localhost:8086/api/trips -ContentType application/json -Body '{"title":"Demo Tunis","startDate":"2026-12-26","endDate":"2027-01-10"}'
Invoke-RestMethod -Method Post "http://localhost:8086/api/trips/$($t.id)/stops" -ContentType application/json -Body '{"cityName":"Tunis","country":"Tunisie","arrivalDate":"2026-12-27","departureDate":"2026-12-30"}'
```
2. Ouvrir http://localhost:15672 → Exchanges → `weatherwise.environment.exchange` → Publish message, routing key `air.quality.updated` :
```json
{"eventType":"AirQualityUpdated","city":"Tunis","aqi":120,"category":"Unhealthy for Sensitive Groups","riskLevel":"MODERATE","timestamp":"2026-12-26T10:30:00"}
```
3. Logs : « Reçu », « enregistrée », « Publié ».
4. Queues → `weather-insights-trip-queue` → Get messages (Ack mode : *Nack message requeue true*).
5. `SELECT * FROM trip_environmental_data;`
6. Publier `abc` avec la même routing key : le message arrive dans `trip-planner-air-quality-errors`.

`timestamp` : format `yyyy-MM-ddTHH:mm:ss`, sans fuseau.

## Keycloak
Realm `weatherwise` : `keycloak/weatherwise-realm.json` (rôles `USER` / `ADMIN`, clients). Ne pas utiliser le profil `dev`.
```powershell
docker compose up -d postgres keycloak        # console : http://localhost:8180 (admin / admin)
mvn spring-boot:run                           # sans profil dev
$token = .\keycloak\get-token.ps1 -Username wissem -Password MonMotDePasse
$h = @{ Authorization = "Bearer $token" }
Invoke-RestMethod http://localhost:8086/api/trips -Headers $h      # 200 ; sans -Headers : 401
```
- Le jeton dure 5 minutes par défaut.
- Keycloak n'importe le fichier que si le realm n'existe pas encore.
- Un voyage créé avec le profil `dev` appartient à `dev-user` : il n'est pas visible avec un jeton.
- Alternative pour l'équipe : `Backend/keycloak/` contient un realm plus complet (client `weatherwise-postman`). N'utiliser qu'un seul des deux.
