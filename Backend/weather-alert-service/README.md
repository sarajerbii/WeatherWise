# Weather-Alert-Service

Microservice WeatherWise : règles d'alerte, détection automatique et manuelle des dépassements de seuil (météo + qualité de l'air), sécurité OAuth2 / JWT Keycloak, messagerie asynchrone RabbitMQ (`weatherwise.events`), notifications par e-mail asynchrones (SMTP) et exposition des alertes actives pour `Trip-Planner-Service`.
Java 17 · Spring Boot 3.4.5 · Spring Cloud 2024.0.1 (Eureka + OpenFeign + Resilience4j) · Spring AMQP (RabbitMQ) · Spring Security (OAuth2 Resource Server) · Spring Data JPA · PostgreSQL (`alert_db`) / H2 (`h2`) · port **8083**.

## Lancer (test rapide, sans PostgreSQL ni services collègues)
Profil `h2` : base en mémoire. L'application démarre même si Keycloak, RabbitMQ, `weather-data-service` et `air-quality-service` sont arrêtés (décodage JWT paresseux, RabbitMQ désactivé par défaut en profil `h2`, fallback Resilience4j).
- IntelliJ : *Run → Edit Configurations → Active profiles : `h2`*, puis lancer `WeatherAlertServiceApplication`.
- Ligne de commande : `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"`

## Lancer avec PostgreSQL
1. Créer la base `alert_db`.
2. Variables d'environnement si besoin : `DB_URL`, `DB_USERNAME` (défaut `postgres`), `DB_PASSWORD` (défaut `postgres`).
3. Lancer sans profil.

## Sécurité (Keycloak — OAuth2 / JWT)
- Serveur Keycloak sur **`http://localhost:8180`**, realm **`weatherwise`** (`KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI`).
- Les rôles Keycloak (`realm_access.roles`) sont convertis en `ROLE_USER` / `ROLE_ADMIN` dans `SecurityConfig`.
- L'identité de l'utilisateur est extraite automatiquement du JWT (`sub`, avec fallback `preferred_username`).
- **Relais OpenFeign :** `BearerTokenRelayInterceptor` propage `Authorization: Bearer <token>` vers les microservices appelés. Pour les appels automatiques `@Scheduled` (sans utilisateur connecté), renseigner `KEYCLOAK_SERVICES_CLIENT_SECRET` (secret du client Keycloak `weather-alert-service`, surchargeable via `KEYCLOAK_SERVICES_CLIENT_ID`) afin d'obtenir automatiquement un jeton technique Client Credentials.
- **Swagger UI :** http://localhost:8083/swagger-ui.html dispose du bouton **Authorize** pour coller un jeton JWT.

## E-mails (SMTP — MailHog ou Gmail)
Ordre de résolution du destinataire :
1. `rule.notificationEmail` (si fourni lors de la création/modification de la règle)
2. Claim JWT **`email`** du compte Keycloak de l'utilisateur (automatique si le champ est omis)
3. `app.mail.default-recipient` (dernier secours)

Aucun appel à `User-Preferences-Service`.

- **Mode local (défaut — MailHog) :** `localhost:1025`, interface http://localhost:8025. Sans serveur SMTP, la notification passe en `FAILED` après 3 essais sans bloquer la détection.
- **Mode SMTP réel (ex. Gmail / Google Workspace) :** passer les variables d'environnement (jamais dans Git) :
  - `MAIL_HOST=smtp.gmail.com`
  - `MAIL_PORT=587`
  - `MAIL_USERNAME=<votre-email>`
  - `MAIL_PASSWORD=<mot-de-passe-application-16-caracteres>`
  - `MAIL_SMTP_AUTH=true`
  - `MAIL_SMTP_STARTTLS=true`
  - `APP_MAIL_FROM=<votre-email>`

## Paramètres surveillés (`WeatherParameter`)
- **Météo (`weather-data-service`)** : `TEMPERATURE`, `WIND_SPEED`, `PRECIPITATION`, `HUMIDITY`
- **Qualité de l'air (`air-quality-service`)** : `AIR_QUALITY_INDEX`, `PM25`, `PM10`, `O3`, `NO2`, `SO2`, `CO`

## API (sécurisée par JWT Keycloak)
| Méthode | URI | Rôle requis | Codes |
|---|---|---|---|
| POST | `/api/alerts/rules` | `USER` / `ADMIN` | 201, 400, 401 |
| GET | `/api/alerts/rules` | `USER` / `ADMIN` | 200, 401 |
| GET | `/api/alerts/rules/{id}` | `USER` / `ADMIN` | 200, 401, 403, 404 |
| PUT | `/api/alerts/rules/{id}` | `USER` / `ADMIN` | 200, 400, 401, 403, 404 |
| DELETE | `/api/alerts/rules/{id}` | `USER` / `ADMIN` | 204, 401, 403, 404 |
| GET | `/api/alerts?status=ACTIVE` | `USER` / `ADMIN` | 200, 400, 401 |
| GET | `/api/alerts/{id}` | `USER` / `ADMIN` | 200, 401, 403, 404 |
| PATCH | `/api/alerts/{id}/status` | `USER` / `ADMIN` | 200, 400, 401, 403, 404, 409 |
| GET | `/api/alerts/{id}/notifications` | `USER` / `ADMIN` | 200, 401, 403, 404 |
| GET | `/api/alerts/notifications` | `USER` / `ADMIN` | 200, 401 |
| GET | `/api/alerts/admin/all` | `ADMIN` | 200, 401, 403 |
| POST | `/api/alerts/evaluate` | `ADMIN` | 200, 400, 401, 403 |
| GET | `/api/alerts/internal/active?city=...` | `USER` / `ADMIN` (jeton transmis par `Trip-Planner`) | 200, 400, 401 |

Swagger : http://localhost:8083/swagger-ui.html · Santé : http://localhost:8083/actuator/health

## Interactions sync/async

| Caller | Called | Type | Endpoint / Mécanisme |
|---|---|---|---|
| `weather-alert-service` (`AlertDetectionScheduler`) | `weather-data-service` (port 8081) | Synchrone (OpenFeign + Eureka + Resilience4j fallback) | `GET /api/weather/observations?cityId={id}&page=0&size=1` (température, vent, humidité) |
| `weather-alert-service` (`AlertDetectionScheduler`) | `weather-data-service` (port 8081) | Synchrone (OpenFeign + Eureka + Resilience4j fallback) | `GET /api/weather/forecasts?cityId={id}&granularity=HOURLY&from={iso}&to={iso}` (précipitations) |
| `weather-alert-service` (`AlertDetectionScheduler`) | `air-quality-service` (port 8087) | Synchrone (OpenFeign + Eureka + Resilience4j fallback) | `GET /api/air-quality/city/{cityId}/current` (AQI, PM2.5, PM10, O3, NO2, SO2, CO) |
| `trip-planner-service` | `weather-alert-service` (port 8083) | Synchrone (REST/JSON) | `GET /api/alerts/internal/active?city={city}` (`parameter`, `severity`, `measuredValue`, `threshold`, `expiresAt`) |
| `weather-alert-service` (`AlertEvaluationService`) | `weather-alert-service` (`NotificationService`) → SMTP (Gmail / MailHog) | Asynchrone (`@Async` + `@TransactionalEventListener`) | Événement interne `AlertTriggeredEvent` → envoi e-mail SMTP non bloquant (3 essais, `PENDING` → `SENT` / `FAILED`) |
| `weather-data-service` | `weather-alert-service` (`WeatherUpdatedListener`) | Asynchrone (RabbitMQ, `weatherwise.events`) | Routing key `weather.updated` → queue `weather-alert.weather.updated.queue` (+ DLQ `weather-alert.weather.updated.dlq`), idempotent (`processed_events`) |
| `air-quality-service` | `weather-alert-service` (`AirQualityDegradedListener`) | Asynchrone (RabbitMQ, `weatherwise.events`) | Routing key `airquality.degraded` → queue `weather-alert.airquality.degraded.queue` (+ DLQ `weather-alert.airquality.degraded.dlq`), idempotent (`processed_events`) |
| `user-preferences-service` | `weather-alert-service` (`PreferencesUpdatedListener`) | Asynchrone (RabbitMQ, queue directe) | Queue `preferences.updated` → cache local `user_preferences_cache` (`notificationsEnabled`, langue `FR`/`EN`/`AR`, unités °C/°F et vent appliqués dans les e-mails) |
| `weather-alert-service` (`AlertEventPublisher`) | Autres services abonnés (ex. `city-favorites-service`) | Asynchrone (RabbitMQ, `weatherwise.events`) | Routing keys `alert.triggered` et `alert.resolved` (`AlertTriggeredMessage`), publié après commit si `RABBITMQ_ENABLED=true` |

## Messagerie asynchrone (RabbitMQ — convention WeatherWise)
Aligné sur la topologie partagée avec `weather-data-service`, `air-quality-service` et `user-preferences-service` :
- **Exchange partagé :** `weatherwise.events` (`topic`, durable) et **DLX :** `weatherwise.dlx` (`direct`, durable)
- **Queues consommées :** `weather-alert.weather.updated.queue` (`weather.updated`), `weather-alert.airquality.degraded.queue` (`airquality.degraded`, avec DLQ et 3 retries), et `preferences.updated` (queue directe de `user-preferences-service` → `user_preferences_cache`).
- **Événements publiés :** `alert.triggered` (nouvelle alerte) et `alert.resolved` (alerte clôturée) sur `weatherwise.events` après commit en base.
- **Idempotence :** table JPA `processed_events` (`event_id`) pour éviter de traiter deux fois un message redélivré.
- **Activé par défaut en profil normal (`RABBITMQ_ENABLED=true`)** : dès que le service démarre avec RabbitMQ sur `localhost:5672`, les queues sont déclarées automatiquement sans réglage supplémentaire.
- **Désactivé par défaut en profil `h2`** (et tests unitaires) pour démarrer sans broker local ; surcharge possible avec `RABBITMQ_ENABLED=true` ou `false` (et `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, `RABBITMQ_PASSWORD`).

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
- Tests automatisés (sans Keycloak, sans RabbitMQ ni PostgreSQL) : `.\mvnw.cmd test` (21 tests).
- Postman : importer `WeatherAlert.postman_collection.json`, renseigner les variables `userToken` (jeton `amine`) et `adminToken` (jeton `ahmed`), puis exécuter les dossiers dans l'ordre.

## Eureka (découverte de services)
Le service s'enregistre sous le nom **WEATHER-ALERT-SERVICE** dans le serveur Eureka (`Backend/eureka-server`, port 8761).
Ordre de démarrage : Eureka Server, puis ce service. Dashboard : http://localhost:8761
Deuxième instance : ajouter l'option VM `-Dserver.port=8093`.

## Actuator (observabilité)
- `/actuator/health` : état (`db`, `diskSpace`, `ping`, `alerts`) ; le statut est publié dans Eureka (`UP` / `DOWN`)
- `/actuator/info` : nom, version, description
- `/actuator/metrics` : métriques (ex. `/actuator/metrics/http.server.requests`)

Captures : `docs/screenshots/`.
