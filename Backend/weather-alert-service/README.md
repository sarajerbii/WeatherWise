# Weather-Alert-Service

Microservice WeatherWise : règles d'alerte, détection automatique et manuelle des dépassements de seuil (météo + qualité de l'air), notifications par e-mail asynchrones et exposition des alertes actives pour `Trip-Planner-Service`.
Java 17 · Spring Boot 3.4.5 · Spring Cloud 2024.0.1 (Eureka + OpenFeign + Resilience4j) · Spring Data JPA · PostgreSQL (`alert_db`) / H2 (`h2`) · port **8083**.

## Lancer (test rapide, sans PostgreSQL ni services collègues)
Profil `h2` : base en mémoire. L'application démarre même si `weather-data-service` et `air-quality-service` sont arrêtés (fallback Resilience4j).
- IntelliJ : *Run → Edit Configurations → Active profiles : `h2`*, puis lancer `WeatherAlertServiceApplication`.
- Ligne de commande : `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"`

## Lancer avec PostgreSQL
1. Créer la base `alert_db`.
2. Variables d'environnement si besoin : `DB_URL`, `DB_USERNAME` (défaut `postgres`), `DB_PASSWORD` (défaut `postgres`).
3. Lancer sans profil.

## E-mails (MailHog)
Serveur SMTP de test sur `localhost:1025`, interface sur http://localhost:8025.
`docker run -p 1025:1025 -p 8025:8025 mailhog/mailhog`
Sans MailHog, la notification est enregistrée avec le statut `FAILED` (3 essais), la détection n'est pas bloquée.
Ordre de résolution du destinataire : `rule.notificationEmail` → claim JWT `email` (étape Keycloak) → `app.mail.default-recipient` (aucun appel à `User-Preferences-Service`).

## Paramètres surveillés (`WeatherParameter`)
- **Météo (`weather-data-service`)** : `TEMPERATURE`, `WIND_SPEED`, `PRECIPITATION`, `HUMIDITY`
- **Qualité de l'air (`air-quality-service`)** : `AIR_QUALITY_INDEX`, `PM25`, `PM10`, `O3`, `NO2`, `SO2`, `CO`

## API (identité temporaire par en-têtes, remplacée par le JWT Keycloak)
| Méthode | URI | Rôle | Codes |
|---|---|---|---|
| POST | `/api/alerts/rules` | USER | 201, 400 |
| GET | `/api/alerts/rules` | USER | 200 |
| GET | `/api/alerts/rules/{id}` | USER | 200, 403, 404 |
| PUT | `/api/alerts/rules/{id}` | USER | 200, 400, 403, 404 |
| DELETE | `/api/alerts/rules/{id}` | USER | 204, 403, 404 |
| GET | `/api/alerts?status=ACTIVE` | USER | 200, 400 |
| GET | `/api/alerts/{id}` | USER | 200, 403, 404 |
| PATCH | `/api/alerts/{id}/status` | USER | 200, 400, 403, 404, 409 |
| GET | `/api/alerts/{id}/notifications` | USER | 200, 403, 404 |
| GET | `/api/alerts/notifications` | USER | 200 |
| GET | `/api/alerts/admin/all` | ADMIN | 200, 403 |
| POST | `/api/alerts/evaluate` | ADMIN | 200, 400, 403 |
| GET | `/api/alerts/internal/active?city=...` | Interne (sans `X-User-Id`) | 200, 400 |

En-têtes : `X-User-Id` (défaut `demo-user`), `X-User-Role: ADMIN` pour les routes ADMIN. Aucun en-tête requis sur `/api/alerts/internal/**`.
Swagger : http://localhost:8083/swagger-ui.html · Santé : http://localhost:8083/actuator/health

## Interactions sync/async

| Caller | Called | Type | Endpoint / Mécanisme |
|---|---|---|---|
| `weather-alert-service` (`AlertDetectionScheduler`) | `weather-data-service` (port 8081) | Synchrone (OpenFeign + Eureka + Resilience4j fallback) | `GET /api/weather/observations?cityId={id}&page=0&size=1` (température, vent, humidité) |
| `weather-alert-service` (`AlertDetectionScheduler`) | `weather-data-service` (port 8081) | Synchrone (OpenFeign + Eureka + Resilience4j fallback) | `GET /api/weather/forecasts?cityId={id}&granularity=HOURLY&from={iso}&to={iso}` (précipitations) |
| `weather-alert-service` (`AlertDetectionScheduler`) | `air-quality-service` (port 8087) | Synchrone (OpenFeign + Eureka + Resilience4j fallback) | `GET /api/air-quality/city/{cityId}/current` (AQI, PM2.5, PM10, O3, NO2, SO2, CO) |
| `trip-planner-service` | `weather-alert-service` (port 8083) | Synchrone (REST/JSON, sans `X-User-Id`) | `GET /api/alerts/internal/active?city={city}` (`parameter`, `severity`, `measuredValue`, `threshold`, `expiresAt`) |
| `weather-alert-service` (`AlertEvaluationService`) | `weather-alert-service` (`NotificationService`) → SMTP / MailHog | Asynchrone (`@Async` + `@TransactionalEventListener`) | Événement interne `AlertTriggeredEvent` → envoi e-mail SMTP (3 essais, `PENDING` → `SENT` / `FAILED`) |

## Détection planifiée (`@Scheduled`)
`AlertDetectionScheduler` s'exécute périodiquement pour chaque couple distinct `(ville, paramètre)` des règles actives :
1. Résout `cityId` (`rule.cityId`, sinon table de correspondance `app.cities` dans `application.yml`).
2. Appelle `WeatherDataClient` ou `AirQualityClient` via OpenFeign (sans URL en dur, résolu par Eureka).
3. En cas d'indisponibilité ou timeout, le fallback Resilience4j journalise un avertissement et le cycle continue sans erreur.
4. Appelle `AlertEvaluationService.evaluate(...)` → création `WeatherAlert` (`ACTIVE`, sans doublon) → publication `AlertTriggeredEvent` → envoi e-mail asynchrone.

Variables d'environnement configurables :
- `ALERT_SCHEDULER_ENABLED` (défaut `true`)
- `ALERT_SCHEDULER_INTERVAL_MS` (défaut `60000`)
- `ALERT_SCHEDULER_INITIAL_DELAY_MS` (défaut `15000`)
- `FEIGN_CONNECT_TIMEOUT_MS` (défaut `3000`), `FEIGN_READ_TIMEOUT_MS` (défaut `5000`)

## Tester
Importer `WeatherAlert.postman_collection.json` dans Postman et exécuter les dossiers dans l'ordre (y compris le dossier **4. Interactions (Air Quality + Internal Trip-Planner)**).
Tests automatisés : `.\mvnw.cmd test`

## Eureka (découverte de services)
Le service s'enregistre sous le nom **WEATHER-ALERT-SERVICE** dans le serveur Eureka (`Backend/eureka-server`, port 8761).
Ordre de démarrage : Eureka Server, puis ce service. Dashboard : http://localhost:8761
Deuxième instance : ajouter l'option VM `-Dserver.port=8093`.

## Actuator (observabilité)
- `/actuator/health` : état (`db`, `diskSpace`, `ping`, `alerts`) ; le statut est publié dans Eureka (`UP` / `DOWN`)
- `/actuator/info` : nom, version, description
- `/actuator/metrics` : métriques (ex. `/actuator/metrics/http.server.requests`)

Captures : `docs/screenshots/`.
