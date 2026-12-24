# Keycloak — WeatherWise (prêt à intégrer)

Serveur d'identité de la plateforme : comptes, connexion, rôles `USER` / `ADMIN`, jetons JWT (OAuth2 / OpenID Connect).
Ce dossier se place dans `Backend/keycloak/` et remplace l'ancien `weatherwise-realm.json`.
Il applique les deux ateliers : sécurisation d'un **microservice** (atelier 1) et sécurisation de la **Gateway** (atelier 2).

```
keycloak/
├── weatherwise-realm.json          ← realm à importer (rôles, clients) : AUCUN secret ni mot de passe
├── scripts/
│   ├── start-keycloak.bat          ← démarre Keycloak (Windows), port 8180, importe le realm
│   ├── setup-dev-users.ps1         ← crée ahmed (ADMIN) et amine (USER), affiche le secret du client de test
│   ├── get-token.ps1               ← obtient un jeton et affiche ses rôles
│   └── *.sh                        ← équivalents Linux / macOS
├── spring/
│   ├── pom-dependencies.xml        ← dépendances (Boot 4, Boot 3, Gateway)
│   ├── application-keycloak.properties
│   ├── weather-data-service/SecurityConfig.java
│   ├── weather-alert-service/SecurityConfig.java
│   ├── gateway/SecurityConfig.java
│   └── common/BearerTokenRelayInterceptor.java   ← relais du jeton pour OpenFeign
└── postman/WeatherWise-Keycloak.postman_collection.json
```

## Ce que contient le realm `weatherwise`

| Élément | Configuration |
|---|---|
| Rôles de realm | `USER` ; `ADMIN` (hérite de `USER`, donc un jeton d'administrateur contient les deux) ; `USER` est attribué par défaut à toute nouvelle inscription |
| Inscription, mot de passe oublié | Activés (rapport : inscription et réinitialisation gérées par Keycloak) |
| Durée d'un jeton | 5 minutes |
| Client `weatherwise-frontend` | **Public**, flux Authorization Code avec **PKCE obligatoire** (S256), redirections `http://localhost:4200/*` : c'est le client d'Angular |
| Client `weatherwise-postman` | Confidentiel, **mot de passe utilisateur** (Direct Access Grants) : sert à obtenir un jeton d'utilisateur de test dans Postman ou les scripts. Secret généré par Keycloak. |
| Client `weatherwise-services` | Confidentiel, **Client Credentials** : jeton partagé d'un service sans utilisateur (fallback / exemples Postman) |
| Clients par microservice | `gateway`, `weather-data-service`, `weather-alert-service`, `air-quality-service`, `city-favorites-service`, `user-preferences-service`, `trip-planner-service`, `forecast-service`, `weather-insights-service` : confidentiels, **Client Credentials**, chacun avec son compte de service `service-account-<clientId>` portant le rôle `USER`. Chaque service Spring utilise **son propre client** (secret : `<CLIENT_ID>_SECRET`, ex. `WEATHER_DATA_SERVICE_SECRET`) |
| Groupe `users` | Groupe par défaut (`defaultGroups`) : tout nouvel utilisateur inscrit reçoit le rôle `USER` automatiquement |
| Utilisateurs | Les comptes de service sont dans le fichier ; les utilisateurs métier sont créés par `setup-dev-users` (pas de mot de passe dans le dépôt) |

Différences avec les ateliers : rôles **de realm** en majuscules (le jeton contient `realm_access.roles`), client public avec PKCE pour le front, Keycloak sur le port **8180** (le 8080 est celui de la Gateway), émetteur des jetons fixé à `http://localhost:8180`.

**Secrets des clients de service.** Keycloak génère un secret à l'import (aucun secret dans le dépôt). Dans la console (`http://localhost:8180`, Clients → `<client>` → Credentials → Client secret), récupérez-les puis renseignez `Backend/.env` (modèle : `Backend/.env.example`) :

| Service consommateur | Client Keycloak | Variable |
|---|---|---|
| Weather-Data-Service | `weather-data-service` | `WEATHER_DATA_SERVICE_SECRET` |
| Weather-Alert-Service | `weather-alert-service` | `WEATHER_ALERT_SERVICE_SECRET` |
| City & Favorites-Service | `city-favorites-service` | `CITY_FAVORITES_SERVICE_SECRET` |
| Air-Quality-Service | `air-quality-service` | `AIR_QUALITY_SERVICE_SECRET` |

Les clients `gateway`, `user-preferences-service`, `trip-planner-service`, `forecast-service` et `weather-insights-service` sont déjà prêts dans le realm pour les évolutions futures (aucun secret à fournir aujourd'hui).

## 1. Démarrer Keycloak (Windows, sans Docker)

1. **Java** : installez le JDK demandé par la version de Keycloak que vous téléchargez. Pour Keycloak 26.7, la documentation officielle demande OpenJDK 25 (`java -version` pour vérifier).
2. Téléchargez le zip sur keycloak.org et décompressez-le, par exemple dans `C:\keycloak-26.7.5`.
3. Définissez la variable puis **rouvrez le terminal** :
   ```powershell
   setx KEYCLOAK_HOME "C:\keycloak-26.7.5"
   ```
4. Lancez :
   ```powershell
   cd Backend\keycloak\scripts
   .\start-keycloak.bat
   ```
   Le premier démarrage prend une à deux minutes. Le realm est importé automatiquement s'il n'existe pas encore.
5. Console d'administration : http://localhost:8180 (compte `admin`, mot de passe `admin` : **développement local uniquement**, modifiable avec `KC_BOOTSTRAP_ADMIN_PASSWORD` avant le premier démarrage).
6. Vérification : http://localhost:8180/realms/weatherwise/.well-known/openid-configuration affiche du JSON dont `"issuer": "http://localhost:8180/realms/weatherwise"`.

Si le script PowerShell est bloqué : `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`.

## 2. Créer les utilisateurs de test

Un seul membre de l'équipe le fait, puis partage les identifiants hors du dépôt.
```powershell
.\setup-dev-users.ps1        # demande le mot de passe des utilisateurs de test
```
Le script crée `ahmed` (rôle `ADMIN`) et `amine` (rôle `USER`), relançable sans danger, puis affiche le **secret du client** `weatherwise-postman` (ne le committez pas).

Obtenir un jeton :
```powershell
.\get-token.ps1 -Username ahmed
```
Il affiche l'utilisateur, ses rôles, l'émetteur et la durée, puis copie le jeton dans le presse-papiers.

## 3. Intégrer dans chaque composant

| Composant | Atelier | Fichiers à utiliser |
|---|---|---|
| Weather-Data (Boot 4, MVC) | 1 | `pom-dependencies.xml` (bloc Boot 4), `application-keycloak.properties`, `weather-data-service/SecurityConfig.java` |
| Weather-Alert (Boot 3.4) | 1 | `pom-dependencies.xml` (bloc Boot 3), propriétés, `weather-alert-service/SecurityConfig.java` |
| Autres services Spring (City, Preferences, Trip) | 1 | Même chose : copier `SecurityConfig.java` d'un service, adapter le `package` et les règles `requestMatchers` |
| Gateway | 2 | `pom-dependencies.xml` (bloc Gateway), propriété `issuer-uri`, `gateway/SecurityConfig.java` |
| Appels OpenFeign entre services | — | `common/BearerTokenRelayInterceptor.java` |
| Weather-Insights (Django) | — | Dans `.env` : `KEYCLOAK_AUTH_ENABLED=true`, `KEYCLOAK_ISSUER=http://localhost:8180/realms/weatherwise` |
| Front Angular | — | Rien à faire : `environment.ts` pointe déjà sur ce realm ; lancer `npm start` (pas `start:service`) |

Pour chaque service Spring : (1) copier les dépendances dans `pom.xml`, (2) ajouter les deux propriétés `issuer-uri` / `jwk-set-uri`, (3) copier `SecurityConfig.java` (en changeant la première ligne `package`), (4) relancer.

**Rôles : le point à ne pas oublier.** Spring lit les droits dans le claim `scope`, mais Keycloak place les rôles dans `realm_access.roles`. Le convertisseur de chaque `SecurityConfig` les transforme en `ROLE_USER` / `ROLE_ADMIN`. Sans lui, `hasRole("ADMIN")` refuse même `ahmed`.

**Identité de l'utilisateur** : dans les contrôleurs, remplacez les en-têtes provisoires par le jeton.
```java
// avant : @RequestHeader("X-User-Id") String userId
public AlertRuleResponse create(@Valid @RequestBody AlertRuleRequest request,
                                @AuthenticationPrincipal Jwt jwt) {
    return service.create(request, jwt.getSubject());   // identifiant Keycloak (claim sub)
}
```
(import `org.springframework.security.core.annotation.AuthenticationPrincipal` et `org.springframework.security.oauth2.jwt.Jwt`.) Le contrôle manuel de `X-User-Role` devient `@PreAuthorize("hasRole('ADMIN')")` ou une règle dans `SecurityConfig`.

**Appel d'un service depuis un listener RabbitMQ** (ex. City-Favorites vers Weather-Data) : il n'y a pas d'utilisateur, donc pas de jeton à relayer. Le service utilise **son propre client** (`client-id` = nom du service, ex. `city-favorites-service`) en Client Credentials ; le secret se récupère dans la console Keycloak, Clients, `<nom-du-service>`, Credentials, et se passe via la variable `<NOM_DU_SERVICE>_SECRET`.

## 4. Tester, dans l'ordre des ateliers

Démarrage : Keycloak, Eureka, services, Gateway, front.

| # | Test | Résultat attendu |
|---|---|---|
| 1 | `GET /api/weather/observations?cityId=1` sans jeton, direct (8081) | **401** |
| 2 | Même appel via la Gateway (8080) | **401** |
| 3 | Même appel avec le jeton d'amine (USER) | **200** |
| 4 | `POST /api/weather/observations` avec le jeton d'amine | **403** |
| 5 | Même `POST` avec le jeton d'ahmed (ADMIN) | **201** |
| 6 | `GET /api/insights/rules` via la Gateway avec amine | **403** |
| 7 | Jeton falsifié ou expiré (5 minutes) | **401** |
| 8 | `GET /actuator/health` sans jeton | **200** |
| 9 | Front : connexion | Redirection vers Keycloak, retour connecté |

Postman : importez `postman/WeatherWise-Keycloak.postman_collection.json`, renseignez les variables `clientSecret`, `servicesSecret` et `userPassword` dans la collection, puis exécutez les dossiers dans l'ordre (22 requêtes avec tests).

## 5. Dépannage

| Symptôme | Cause probable |
|---|---|
| 401 avec un jeton valide | L'émetteur du jeton ne correspond pas exactement à `issuer-uri` (`localhost` ≠ `127.0.0.1`). Le script de démarrage fixe l'émetteur avec `--hostname=http://localhost:8180`. |
| 403 pour `ahmed` | Le convertisseur de rôles manque, ou les rôles ont été créés en minuscules ou comme rôles de client |
| Keycloak ne démarre pas | Version de Java insuffisante, ou port 8180 déjà utilisé |
| `setup-dev-users.ps1` échoue | Keycloak arrêté, ou mot de passe administrateur modifié (`-AdminPassword`) |
| Le navigateur est bloqué (CORS) | Les pré-requêtes `OPTIONS` ne sont pas autorisées à la Gateway (déjà réglé dans `gateway/SecurityConfig.java`) |
| Un jeton Client Credentials est refusé | Vérifiez que le `client-id` correspond au client du service et que son compte de service `service-account-<clientId>` porte le rôle `USER` ; le secret doit être celui du bon client |
| Le service échoue au premier appel | Keycloak arrêté : avec `issuer-uri`, Spring ne le contacte qu'à la première requête |

## 6. Sécurité du dépôt

Ne committez jamais : secrets des clients, mots de passe des utilisateurs de test, ni le dossier `data` de Keycloak. Après une modification du realm dans la console, utilisez *Realm settings*, *Action*, *Partial export* : Keycloak masque les secrets dans l'export.
