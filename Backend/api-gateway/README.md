# API Gateway — WeatherWise

Point d'entrée unique du backend (Spring Cloud Gateway Server WebFlux), port **8093**.
Version **dynamique** : les routes utilisent `lb://<nom-du-service>`, l'adresse et le port de chaque service sont résolus via **Eureka**.

## Route du User-Preferences-Service

| Route exposée | Service cible (Eureka) |
|---|---|
| `/api/preferences/**` | `lb://user-preferences-service` |

Le chemin est transmis tel quel : `GET http://localhost:8093/api/preferences/me` arrive sur `GET /api/preferences/me` du service.

## Sécurité (Keycloak)

OAuth2 Resource Server réactif (`SecurityConfig`) : hors `/eureka/**`, **toutes** les routes exigent un token du realm `JobBoardKeycloack`.

## Lancer (ordre)

1. MySQL, puis Keycloak (port 8080)
2. Serveur Eureka (`http://localhost:8761`)
3. User-Preferences-Service (port 8085, avec `DB_PASSWORD` défini si besoin)
4. La gateway :
   ```powershell
   cd Backend\api-gateway
   .\mvnw.cmd spring-boot:run
   ```

## Tester

- Dashboard Eureka : `GATEWAY` et `USER-PREFERENCES-SERVICE` doivent être UP.
- Postman (collection User-Preferences) : mettre la variable `baseUrl` à `http://localhost:8093`, avec un token Keycloak (`Authorization: Bearer ...`).
- `GET http://localhost:8093/actuator/health` avec un token (la gateway expose `gateway,health`).
