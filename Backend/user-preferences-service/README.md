# User-Preferences-Service

Microservice WeatherWise de gestion des **préférences utilisateur** (Membre 4 — Ghassen Denguir).

| | |
|---|---|
| Techno | Java 17 · Spring Boot 3.5.x · Spring Cloud 2025.0.0 · Spring Data JPA · MySQL 8 |
| Port | `8085` |
| Base | `preferences_db` (MySQL, créée automatiquement) |
| Serveur MySQL | `localhost:3306` (serveur MySQL 8 partagé avec `location_db` du City & Favorites-Service) |
| Route passerelle | `/api/preferences/**` |

## État d'avancement

- CRUD des préférences, client Eureka, Actuator.
- Sécurité Keycloak : l'utilisateur est le claim `sub` du JWT ; `GET /{userId}` est réservé au rôle `admin`.
- **Communications synchrone (OpenFeign) et asynchrone (RabbitMQ)** : voir la section « Communications ».

## Lancer

```bash
# Ordre de démarrage (atelier) : MySQL, puis le serveur Eureka (projet « eureka », port 8761), puis ce service
# MySQL doit tourner sur localhost:3306
export DB_USERNAME=root
export DB_PASSWORD=...        # laisser vide si root n'a pas de mot de passe
# Optionnel (valeurs par défaut) : DB_HOST=localhost  DB_PORT=3306  DB_NAME=preferences_db
./mvnw spring-boot:run        # (mvnw.cmd sous Windows)
./mvnw test                   # tests unitaires (sans MySQL)
```

## Base de données

Selon le rapport (§4.2 à §4.4), ce service utilise **MySQL 8** : base `preferences_db` sur le **serveur MySQL partagé, port 3306**
(avec `location_db`). Les ports 33061 et 33062 sont réservés aux serveurs MySQL dédiés à Insights et Keycloak : ne pas les utiliser ici.

## Eureka et Actuator (ateliers)

- Enregistrement dans Eureka sous le nom `USER-PREFERENCES-SERVICE` : http://localhost:8761
- `GET http://localhost:8085/actuator/health` (détail des composants : db, diskSpace, ping…)
- `GET http://localhost:8085/actuator/info`
- `GET http://localhost:8085/actuator/metrics`
- Test de panne (atelier) : arrêter MySQL, rappeler `/actuator/health` (DOWN) et regarder le statut dans le dashboard Eureka, puis redémarrer MySQL.

## Communications

Méthode des ateliers : **OpenFeign + Eureka** (synchrone) et **RabbitMQ** (asynchrone, `RabbitTemplate` / `@RabbitListener`).

| N° | Type | Rôle de ce service | Autre service | Implémentation |
|---|---|---|---|---|
| 1 | Synchrone (REST) | **Serveur** | Weather-Alert-Service (client) | `GET /api/preferences/{userId}` (déjà existant, rôle `admin`) : langue, canal, notifications actives |
| 2 | Synchrone (REST) | **Client** | City & Favorites (serveur) | `PATCH /api/preferences/me/default-city` : `CityFavoritesClient` (`@FeignClient`) appelle `GET /api/cities/favorites` ; la ville doit être l'un des favoris (`city.id`), sinon **409** ; service indisponible : **503** |
| 3 | Asynchrone (RabbitMQ) | **Producteur** | Weather-Alert-Service (consommateur) | `PreferencesProducer` publie dans la file `preferences.updated` après un `PUT /me` ou un `PATCH /me/notifications` |
| 4 | Asynchrone (RabbitMQ) | **Consommateur** | City & Favorites (producteur) | `FavoriteConsumer` écoute la queue `user-preferences.favorite-added.queue`, liée à l'exchange `weatherwise.events` (routing key `favorite.added`) : la ville devient la ville par défaut si l'utilisateur n'en a pas encore |

### Messages (texte JSON)

`preferences.updated` (publié par ce service) :
```json
{"userId":"<sub Keycloak>","temperatureUnit":"FAHRENHEIT","windSpeedUnit":"MPH","language":"EN","notificationChannel":"EMAIL","notificationsEnabled":false}
```

`favorite.added` (publié par City & Favorites sur l'exchange `weatherwise.events`, routing key `favorite.added` ; seuls `userId` et `cityId` sont lus) :
```json
{"eventId":"...","userId":"<sub Keycloak>","cityId":5,"name":"Tunis","latitude":36.8,"longitude":10.18}
```

### Contrat de City & Favorites (déjà implémenté)

- Nom Eureka : `city-favorites-service` ; `GET /api/cities/favorites` renvoie `[{id, alias, addedAt, city:{id, name, country, latitude, longitude, timezone}, activeAlert}]`.
- Exchange `weatherwise.events` (topic, durable) : ce service le déclare avec les mêmes paramètres ; sa queue `user-preferences.favorite-added.queue` y est liée.
- **À aligner côté Keycloak** : City & Favorites valide le token avec `KEYCLOAK_ISSUER_URI` / `KEYCLOAK_JWKS_URI` (par défaut le realm `weatherwise`) et exige un **rôle de realm** `USER` ou `ADMIN` (`realm_access.roles`). Le token transmis par Feign doit donc venir du même realm et porter ce rôle, sinon l'appel est refusé (403 ou 401, vu comme 503 ici).

### Ce que Weather-Alert doit respecter

- Consommer la queue `preferences.updated` (durable, déclarée aussi par ce service) ; lire un profil avec `GET /api/preferences/{userId}` et un token ayant le rôle `admin`.

### RabbitMQ

Configuration (comme l'atelier) : `localhost:5672`, utilisateur `guest` / `guest`. Interface : http://localhost:15672.

**Démarrer RabbitMQ avant le service** : s'il est arrêté, l'indicateur de santé `rabbit` passe DOWN, donc le service apparaît DOWN dans Eureka.
(Le CRUD continue de répondre si RabbitMQ s'arrête en cours de route : l'événement n'est alors simplement pas publié.)

### Tester

1. **Asynchrone, production** : faire un `PUT /me` ou un `PATCH /me/notifications`, puis dans l'interface RabbitMQ (*Queues*, `preferences.updated`, *Get messages*) lire le message JSON. Sans consommateur, les messages restent dans la file.
2. **Asynchrone, consommation** : ajouter un favori dans City & Favorites (`POST /api/cities/favorites`) puis `GET /me` : `defaultCityId` vaut la ville ajoutée (s'il était vide). Sans City & Favorites, dans l'interface RabbitMQ : *Exchanges*, `weatherwise.events`, *Publish message*, routing key `favorite.added`, payload `{"userId":"<sub de amine>","cityId":5}`. Un second message avec une autre ville ne change rien.
3. **Synchrone, client** : `PATCH /me/default-city` avec `{"defaultCityId": 5}`. Sans City & Favorites démarré : **503**. Avec City & Favorites : **200** si la ville 5 est un des favoris de l'utilisateur, **409** sinon. La console affiche l'appel Feign (`---> GET http://CITY-FAVORITES-SERVICE/api/cities/favorites`).
4. **Synchrone, serveur** : `GET /api/preferences/{userId}` avec un token `admin` (c'est l'appel que fera Weather-Alert).

## Contrat d'API

| Méthode | Endpoint | Description | Codes |
|---|---|---|---|
| GET | `/api/preferences/me` | Lire mes préférences (profil créé si absent) | 200 · 401 |
| PUT | `/api/preferences/me` | Remplacer mes préférences | 200 · 400 · 401 |
| PATCH | `/api/preferences/me/notifications` | Activer / couper les notifications | 200 · 400 · 401 |
| PATCH | `/api/preferences/me/default-city` | Choisir ma ville par défaut (vérifiée dans City & Favorites) | 200 · 400 · 401 · 409 · 503 |
| GET | `/api/preferences/{userId}` | Lecture inter-services (rôle `admin`) | 200 · 401 · 403 · 404 |
| DELETE | `/api/preferences/me` | Réinitialiser mon profil | 204 · 401 |

Valeurs par défaut du profil : `CELSIUS`, `KM_H`, `FR`, `EMAIL`, notifications activées.

Énumérations : `TemperatureUnit` (CELSIUS, FAHRENHEIT) · `WindSpeedUnit` (KM_H, M_S, MPH) ·
`Language` (FR, EN, AR) · `NotificationChannel` (EMAIL).

## Exemples (curl)

```bash
curl -H "X-User-Id: user-1" http://localhost:8085/api/preferences/me

curl -X PUT http://localhost:8085/api/preferences/me \
  -H "X-User-Id: user-1" -H "Content-Type: application/json" \
  -d '{"temperatureUnit":"FAHRENHEIT","windSpeedUnit":"MPH","language":"EN","notificationChannel":"EMAIL","notificationsEnabled":true}'

curl -X PATCH http://localhost:8085/api/preferences/me/notifications \
  -H "X-User-Id: user-1" -H "Content-Type: application/json" \
  -d '{"notificationsEnabled":false}'

curl http://localhost:8085/api/preferences/user-1

curl -X DELETE -H "X-User-Id: user-1" http://localhost:8085/api/preferences/me
```

Réponse d'erreur type :

```json
{ "timestamp": "2026-11-21T13:00:00Z", "status": 400, "error": "Bad Request",
  "message": "language : language est obligatoire", "path": "/api/preferences/me" }
```

## Structure

```
src/main/java/com/weatherwise/user_preferences_service/
├── UserPreferencesServiceApplication.java
├── controller/   UserPreferenceController
├── service/      UserPreferenceService
├── repository/   UserPreferenceRepository
├── entity/       UserPreference
├── dto/          UserPreferenceRequest · NotificationToggleRequest · UserPreferenceResponse
├── enums/        TemperatureUnit · WindSpeedUnit · Language · NotificationChannel
└── exception/    GlobalExceptionHandler · ErrorResponse · PreferenceNotFoundException · MissingUserIdentityException
```

## Prochaines étapes

1. Documentation Swagger / OpenAPI.
2. Dockerfile et entrée `docker-compose` (service + RabbitMQ).
