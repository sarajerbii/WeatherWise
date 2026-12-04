# Weather-Alert-Service

Microservice WeatherWise : règles d'alerte, détection des dépassements de seuil, notifications par e-mail.
Java 17 · Spring Boot 3.4 · Spring Data JPA · PostgreSQL (`alert_db`) · port **8083**.

## Lancer (test rapide, sans PostgreSQL)
Profil `h2` : base en mémoire.
- IntelliJ : *Run → Edit Configurations → Active profiles : `h2`*, puis lancer `WeatherAlertServiceApplication`.
- Ligne de commande (Maven installé) : `mvn spring-boot:run "-Dspring-boot.run.profiles=h2"`

## Lancer avec PostgreSQL
1. Créer la base `alert_db`.
2. Variables d'environnement si besoin : `DB_USERNAME` (défaut `postgres`), `DB_PASSWORD` (défaut `postgres`).
3. Lancer sans profil.

## E-mails (MailHog)
Serveur SMTP de test sur `localhost:1025`, interface sur http://localhost:8025.
`docker run -p 1025:1025 -p 8025:8025 mailhog/mailhog`
Sans MailHog, la notification est enregistrée avec le statut `FAILED` (3 essais), la détection n'est pas bloquée.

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

En-têtes : `X-User-Id` (défaut `demo-user`), `X-User-Role: ADMIN` pour les routes ADMIN.
Swagger : http://localhost:8083/swagger-ui.html · Santé : http://localhost:8083/actuator/health

## Tester
Importer `WeatherAlert.postman_collection.json` dans Postman et exécuter les dossiers dans l'ordre.

## Flux de détection
`POST /api/alerts/evaluate` → règles actives de la ville et du paramètre → seuil dépassé ? →
`WeatherAlert` (ACTIVE) → événement `AlertTriggeredEvent` → **envoi asynchrone** de l'e-mail →
`AlertNotification` (PENDING → SENT / FAILED). Pas de doublon tant qu'une alerte ACTIVE de la même règle existe.

## Eureka (découverte de services)
Le service s'enregistre sous le nom **WEATHER-ALERT-SERVICE** dans le serveur Eureka (`Backend/eureka-server`, port 8761).
Ordre de démarrage : Eureka Server, puis ce service. Dashboard : http://localhost:8761
Deuxième instance : ajouter l'option VM `-Dserver.port=8093`.

## Actuator (observabilité)
- `/actuator/health` : état (db, diskSpace, ping, alerts) ; le statut est publié dans Eureka (UP / DOWN)
- `/actuator/info` : nom, version, description
- `/actuator/metrics` : métriques (ex. `/actuator/metrics/http.server.requests`)

Captures : `docs/screenshots/`.
