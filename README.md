#  WeatherWise

**Plateforme intelligente de suivi météorologique** — architecture microservices (Java / Spring Boot, Keycloak, Django, Angular).

> Mini-projet « Applications Web Distribuées » — version finale (validation 2).

---

##  Équipe

| Membre | Microservice | Base |
|---|---|---|
| _Nadine Rahal_ | Weather-Data-Service (observations et prévisions) | MongoDB |
| _Khawla Najai_ | Air-Quality-Service | MongoDB |
| _Sara Jerbi_ | Weather-Alert-Service | PostgreSQL |
| _Ghassen Denguir_ | User-Preferences-Service | MySQL |
| _Aziz Sakouhi_ | City & Favorites-Service | MySQL |
| _Wissem Rezgui_ | Trip-Planner-Service | PostgreSQL |
| Équipe | Weather-Insights-Service (partagé, Django), Gateway, Eureka, Keycloak, RabbitMQ, Docker, front | MySQL |

---

##  Lancement

Il faut seulement **Docker Desktop** (environ 7 Go de mémoire libre). Guide détaillé : [`Backend/DOCKER.md`](Backend/DOCKER.md).

1. Copier `Backend/.env.example` en `Backend/.env` et remplacer chaque `a-changer`.
2. Depuis `Backend` :

```powershell
docker compose up -d --build --wait
```

3. Vérifier Eureka, Swagger, 401, 200 et 403 en une commande :

```powershell
.\tools\check-stack.ps1
```

### Adresses

| Quoi | Adresse | Compte |
|---|---|---|
| Application | http://localhost:4200 | `demo-user` (USER) ou `demo-admin` (ADMIN) |
| API Gateway | http://localhost:8088 | jeton Keycloak |
| Documentation des 7 API (Swagger) | http://localhost:8088/swagger-ui.html | jeton : `.\tools\get-token.ps1` |
| Eureka | http://localhost:8761 | aucun |
| Keycloak | http://localhost:8180 | `admin` |
| RabbitMQ | http://localhost:15673 | `weatherwise` |
| E-mails d'alerte (Mailpit) | http://localhost:8025 | aucun |
| Grafana | http://localhost:3000 | aucun (lecture), `admin` pour modifier |
| Prometheus | http://localhost:9090 | aucun |

Les mots de passe des comptes de test sont ceux de `Backend/.env` (`DEMO_USER_PASSWORD`, `DEMO_ADMIN_PASSWORD`…) : aucun n'est publié dans le dépôt.

---

##  Idée et problématique

WeatherWise est une application web de suivi météo : météo actuelle, prévisions, qualité de l'air, villes favorites, préférences, alertes par e-mail, planification de voyages et recommandations. L'authentification est confiée à **Keycloak**, et un service commun **Django** calcule un indice de confort et produit des recommandations.

**Problématique :** comment concevoir une plateforme météo modulaire, personnalisée, capable de détecter les risques et d'aider à planifier ses déplacements, tout en garantissant l'indépendance des services et la sécurité des accès ?

##  Fonctionnalités principales

- Inscription, authentification et autorisations centralisées (Keycloak, rôles USER / ADMIN)
- Météo actuelle et prévisions horaires / journalières
- Qualité de l'air (indice AQI, polluants, historique)
- Recherche de villes et gestion des favoris
- Règles d'alerte (seuils) et notifications par e-mail avec historique
- Préférences utilisateur (unités, langue, notifications)
- Planification de voyages avec résumé météo par étape
- Recommandations et indice de confort

---

##  Architecture

Le front Angular obtient un jeton JWT auprès de **Keycloak**, puis envoie toutes ses requêtes à **Spring Cloud Gateway**, qui valide le jeton et trouve le service dans **Eureka** (routes `lb://`). Chaque microservice a **sa propre base**. Les services se parlent en synchrone avec **OpenFeign** et en asynchrone avec **RabbitMQ**.

![Architecture finale](Documentation/Diagrams/Architecture_finale_logique.png)

Autres diagrammes et séquences : [`Documentation/Diagrams/`](Documentation/Diagrams/)

### Microservices

Les ports des services et des bases sont internes au réseau Docker : de l'extérieur, tout passe par la Gateway.

| Service | Techno | Base | Port | Route de la Gateway | Rôle requis |
|---|---|---|---|---|---|
| Weather-Data | Spring Boot | weather_db (MongoDB) | 8081 | `/api/weather/**` | USER ; écriture ADMIN |
| Air-Quality | Spring Boot | air_quality_db (MongoDB) | 8087 | `/api/air-quality/**` | USER ; écriture ADMIN |
| Weather-Alert | Spring Boot | alert_db (PostgreSQL) | 8083 | `/api/alerts/**` | USER ; `/admin` et `/evaluate` ADMIN |
| City & Favorites | Spring Boot | location_db (MySQL) | 8084 | `/api/cities/**` | USER |
| User-Preferences | Spring Boot | preferences_db (MySQL) | 8085 | `/api/preferences/**` | USER |
| Trip-Planner | Spring Boot | planner_db (PostgreSQL) | 8086 | `/api/trips/**` | USER |
| Weather-Insights (partagé) | Django + Gunicorn | insights_db (MySQL) | 8000 | `/api/insights/**` | USER ; règles ADMIN |

### Communication entre microservices

| Type | Qui appelle | Vers | Si le service est arrêté |
|---|---|---|---|
| OpenFeign | Trip-Planner | City, Weather-Data, Alert, Air-Quality, Insights | résumé partiel, section marquée `UNAVAILABLE` |
| OpenFeign | Weather-Alert | Weather-Data, Air-Quality | disjoncteur Resilience4j + repli |
| OpenFeign | User-Preferences, Weather-Data | City & Favorites | 503 avec message |
| OpenFeign | Air-Quality | City & Favorites | dernière mesure connue, sinon 502 |
| OpenFeign | City & Favorites | Weather-Data | favoris renvoyés sans météo |
| RabbitMQ | 8 types de messages | voir [Postman](Documentation/Postman/README.md) | message gardé dans la file |

La Gateway répond **503** si un service est arrêté. Toutes les erreurs métier suivent le format **Problem Details** (`title`, `status`, `detail`).

### Microservice partagé

Weather-Insights calcule l'indice de confort, le niveau de risque et les recommandations à partir de règles modifiables par l'administrateur. Il est écrit en **Django** pour montrer qu'un service d'une autre technologie s'intègre à la même architecture : il s'enregistre dans Eureka, valide les jetons Keycloak, consomme RabbitMQ, et il est utilisé par Trip-Planner et par le front.

### Sécurité

1. Le frontend redirige l'utilisateur vers Keycloak (Authorization Code + PKCE).
2. Keycloak renvoie un jeton JWT.
3. Le frontend appelle la passerelle avec `Authorization: Bearer <token>`.
4. La passerelle valide la signature et la durée du jeton (JWKS).
5. Chaque microservice contrôle le rôle (USER / ADMIN) et utilise l'identifiant `sub` du jeton.

##  Valeur ajoutée

- **Monitoring** : Prometheus lit les métriques de tous les services, Grafana les affiche dans un tableau déjà installé ; deux règles d'alerte (service arrêté, erreurs 5xx).

##  Écarts par rapport à la validation 1

| Prévu | Réalisé | Raison |
|---|---|---|
| Forecast-Service séparé (8082) | Prévisions intégrées à Weather-Data | Même source (Open-Meteo) et mêmes villes : un appel et une base de moins |
| — | Nouveau service Air-Quality | Domaine distinct, avec ses propres données et alertes |
| Une base MySQL par service | MongoDB, PostgreSQL et MySQL | Mesures en documents (MongoDB), données relationnelles en SQL |
| Échanges REST seulement | REST + RabbitMQ | Un service arrêté ne bloque plus les autres |
| Eureka optionnel | Eureka utilisé par tous les services | Nécessaire aux routes `lb://` et à OpenFeign |
| Config Server optionnel | Non retenu | Les variables d'environnement de Compose suffisent |
| Gateway sur 8080 | Gateway sur 8088 | Port 8080 souvent déjà pris |

---

##  Structure du dépôt

```
WeatherWise/
├── Backend/
│   ├── docker-compose.yml          lance tout
│   ├── .env.example                modèle des mots de passe
│   ├── ApiGateway/   eureka/
│   ├── weather-data-service/       air-quality-service/
│   ├── weather-alert-service/      city-favorites-service/
│   ├── user-preferences-service/   trip-planner-service/
│   ├── weather-insights-service/   (Django)
│   ├── docker/                     realm, scripts SQL, Prometheus, Grafana
│   └── tools/                      get-token.ps1, check-stack.ps1
├── Frontend/Frontend/              Angular
└── Documentation/
    ├── Diagrams/                   architecture et séquences
    ├── Keycloak/                   export du realm
    ├── Postman/                    collection de tests
    └── Presentation/               support de soutenance
```

---

##  Organisation Git et gestion de projet

- `main` : version stable
- `develop` : intégration des fonctionnalités
- `feature/<service>` : une branche par service (ex. `feature/trip-planner-service`), plus `feature/keycloak-config`

Workflow : `feature/*` → Pull Request → `develop` (relecture + tests) → `main`.

Règles : issues pour les tâches importantes, endpoints et JSON définis avant intégration, commits explicites, aucun secret publié (mots de passe, clés API, secrets Keycloak, identifiants SMTP), fichier `.env.example` fourni.

##  Documentation

- Support de soutenance : [`Documentation/Presentation/`](Documentation/Presentation/)
- Diagrammes et séquences : [`Documentation/Diagrams/`](Documentation/Diagrams/)
- Tests Postman (synchrone, asynchrone, sécurité) : [`Documentation/Postman/`](Documentation/Postman/)
- Export du realm Keycloak : [`Documentation/Keycloak/`](Documentation/Keycloak/)
