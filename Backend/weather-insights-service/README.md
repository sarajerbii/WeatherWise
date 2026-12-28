# Weather-Insights-Service (Django)

Microservice **commun** de WeatherWise (rapport, chapitre 3) : indice de confort, niveau de risque et recommandations météo.
Python · Django · Django REST Framework · **MySQL** (`insights_db`) · **Gunicorn** · client **Eureka** · port **8000**.

## Gunicorn n'est pas une base de données

| Rôle | Technologie | Équivalent côté Spring Boot |
|---|---|---|
| Serveur d'application (exécute Django) | **Gunicorn** | Tomcat embarqué |
| Framework web | Django + Django REST Framework | Spring Boot + Spring Web |
| Accès aux données | ORM de Django | Spring Data JPA |
| **Base de données** | **MySQL** (`insights_db`) | MySQL, PostgreSQL ou MongoDB selon le service |

Django fonctionne avec MySQL / MariaDB, PostgreSQL, SQLite et Oracle. Le rapport retient MySQL pour ce service.
Chaîne complète d'une requête : navigateur → Gateway → **Gunicorn** → **Django** → ORM → **MySQL**.

## Contenu du dossier

```
weather-insights-service/
├── manage.py
├── requirements.txt
├── .env.example               ← à copier en .env
├── gunicorn.conf.py           ← serveur de production
├── Dockerfile
├── WeatherInsights.postman_collection.json
├── config/                    ← settings.py (base, Eureka, Keycloak), urls.py
├── insights/
│   ├── models.py              ← RecommendationRule, Recommendation
│   ├── serializers.py · views.py · urls.py   ← API CRUD
│   ├── services.py            ← indice de confort, niveau de risque, règles
│   ├── eureka.py · apps.py    ← enregistrement dans Eureka
│   ├── auth.py                ← validation des JWT Keycloak (désactivée par défaut)
│   ├── admin.py               ← interface d'administration Django
│   ├── migrations/            ← création des tables
│   ├── management/commands/seed_rules.py
│   └── tests/                 ← 52 tests automatiques
└── tools/
    ├── crud_smoke_test.py     ← test CRUD de bout en bout
    └── mock_eureka.py         ← faux serveur Eureka pour tester sans le vrai
```

## Installation (Windows, PowerShell)

```powershell
cd Backend\weather-insights-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
copy .env.example .env
```
Ouvrez `.env` et renseignez au minimum `DB_PASSWORD` (mot de passe MySQL).

### Base MySQL

Dans « MySQL Command Line Client » (ou MySQL Workbench) :
```sql
CREATE DATABASE insights_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Puis, dans le dossier du projet :
```powershell
python manage.py migrate         # crée les tables recommendation_rule et recommendation
python manage.py seed_rules      # 6 règles par défaut (relançable sans danger)
python manage.py runserver 8000
```
Essai rapide sans MySQL : `DB_ENGINE=sqlite` dans `.env` (fichier `db.sqlite3`).

## Tester le CRUD

Le service doit tourner (`python manage.py runserver 8000`), ainsi que Keycloak : un jeton **ADMIN** est demandé.
Pour un essai rapide sans Keycloak : `KEYCLOAK_AUTH_ENABLED=false` dans `.env`.

**1. Script automatique** (17 vérifications, nettoie ses données) :
```powershell
$env:INSIGHTS_TOKEN="<jeton ADMIN>"
python tools\crud_smoke_test.py http://localhost:8000
```
**2. Postman** : importer `WeatherInsights.postman_collection.json` et `../../Documentation/Postman/WeatherWise-Local.postman_environment.json`, remplir `gatewaySecret` et les mots de passe dans l'environnement, puis lancer « Run collection » (27 requêtes).

**3. PowerShell** (exemple avec `KEYCLOAK_AUTH_ENABLED=false` ; sinon ajouter `-Headers @{ Authorization = "Bearer <jeton>" }`) :
```powershell
$rule = @{ name="Brouillard"; parameter="HUMIDITY"; operator="GREATER_THAN"; threshold=95; category="ACTIVITY"; message="Visibilité réduite : prudence."; active=$true } | ConvertTo-Json
$bytes = [System.Text.Encoding]::UTF8.GetBytes($rule)
Invoke-RestMethod -Method Post -Uri http://localhost:8000/api/insights/rules -ContentType "application/json; charset=utf-8" -Body $bytes   # 201
Invoke-RestMethod http://localhost:8000/api/insights/rules                                                                              # liste
Invoke-RestMethod -Method Delete -Uri http://localhost:8000/api/insights/rules/7                                                         # 204
```
**4. Interface d'administration Django** : `python manage.py createsuperuser`, puis http://localhost:8000/admin (création, modification et suppression à la souris, directement dans la base).

### Vérifier dans la base

Après chaque appel, regardez la table dans MySQL Workbench ou en ligne de commande :
```sql
USE insights_db;
SELECT id, name, parameter, operator, threshold, category, active FROM recommendation_rule;
SELECT id, city_id, city_name, category, risk_level, comfort_index, rule_id, generated_at FROM recommendation ORDER BY id DESC;
```
| Appel | Effet attendu dans la base |
|---|---|
| `POST /api/insights/rules` (201) | une ligne de plus dans `recommendation_rule` |
| `PUT` / `PATCH /rules/{id}` (200) | la ligne change (`threshold`, `active`…) |
| `DELETE /rules/{id}` (204) | la ligne disparaît |
| `POST /api/insights/recommendations` (201) | une ligne de plus dans `recommendation` |
| `POST /api/insights/analyze` (200) | une ligne par règle satisfaite dans `recommendation` (sans doublon pendant 30 min) |

### Tests automatiques

```powershell
python manage.py test                       # SQLite en mémoire : ne touche pas à votre base MySQL
$env:TEST_USE_MYSQL="true"; python manage.py test   # sur MySQL (crée puis supprime test_insights_db)
```

## API

Routes exposées par la Gateway sous `/api/insights/**` (le front les appelle sans barre finale).

| Méthode | Route | Rôle | Codes |
|---|---|---|---|
| GET, POST | `/api/insights/rules` | ADMIN | 200, 201, 400 |
| GET, PUT, PATCH, DELETE | `/api/insights/rules/{id}` | ADMIN | 200, 204, 400, 404 |
| GET | `/api/insights/recommendations?city=&cityId=&category=&riskLevel=&limit=` | USER | 200 |
| POST | `/api/insights/recommendations` | ADMIN | 201, 400 |
| GET, PUT, PATCH, DELETE | `/api/insights/recommendations/{id}` | USER (lecture), ADMIN | 200, 204, 400, 404 |
| POST | `/api/insights/comfort` | USER | 200, 400 |
| POST | `/api/insights/risk` | USER | 200, 400 |
| POST | `/api/insights/analyze` | USER | 200, 400 |
| GET | `/api/insights/trip-environment?tripId=&city=&limit=` | USER | 200, 400 |
| GET | `/v3/api-docs` et `/swagger-ui/index.html` | public | 200 |
| GET | `/health` et `/actuator/health` | public | 200, 503 |

Erreurs au format commun de WeatherWise : `{ "status": 404, "error": "…" }` ou `{ "status": 400, "errors": { "champ": "message" } }`.

Règles : `PRECIPITATION` compare la **probabilité de pluie en %** ; une mesure absente désactive la règle correspondante.

## Documentation OpenAPI (Swagger)

- Page interactive : http://localhost:8000/swagger-ui/index.html
- Schéma : http://localhost:8000/v3/api-docs (ajouter `?format=json` pour du JSON)

Pour essayer une route : bouton **Authorize**, coller le jeton Keycloak (sans le mot `Bearer`), puis **Try it out**.
La page est générée depuis le code par `drf-spectacular` et fonctionne sans Internet.

## Eureka (client)

Le service s'enregistre sous le nom **WEATHER-INSIGHTS-SERVICE** (`vipAddress = weather-insights-service`) et envoie un heartbeat toutes les 30 s. L'enregistrement se fait en arrière-plan : si Eureka n'est pas encore démarré, le service démarre quand même et s'enregistre dès qu'Eureka répond.

| Variable `.env` | Rôle | Défaut |
|---|---|---|
| `EUREKA_ENABLED` | active l'enregistrement | `true` |
| `EUREKA_SERVER` | adresse du serveur Eureka | `http://localhost:8761/eureka` |
| `EUREKA_INSTANCE_HOST` / `EUREKA_INSTANCE_IP` | adresse que la Gateway utilisera pour joindre le service | `localhost` / `127.0.0.1` |
| `SERVICE_PORT` | doit correspondre au port réel (`runserver 8000`) | `8000` |

Vérification : démarrer Eureka (`Backend/eureka-server`), puis le service, et ouvrir http://localhost:8761 : **WEATHER-INSIGHTS-SERVICE** apparaît en `UP`.
Sans le vrai serveur : `python tools\mock_eureka.py 8761` affiche l'enregistrement et les heartbeats.
Seul un vrai serveur (`runserver` ou Gunicorn) s'enregistre : `migrate`, `test` ou `seed_rules` ne le font jamais.

Route à ajouter côté Spring Cloud Gateway (par le responsable de la passerelle) :
```yaml
- id: weather-insights
  uri: lb://weather-insights-service
  predicates:
    - Path=/api/insights/**
```

## Keycloak

Actif par défaut, avec `KEYCLOAK_ISSUER=http://localhost:8180/realms/weatherwise`. Pour le couper en local : `KEYCLOAK_AUTH_ENABLED=false`.
Le service vérifie la signature (JWKS), l'expiration et l'émetteur du jeton, puis les rôles `USER` / `ADMIN` (colonne « Rôle » ci-dessus). `/health` reste public.

## Production et Docker

Gunicorn (Linux) : `gunicorn config.wsgi:application -c gunicorn.conf.py`. Gunicorn ne fonctionne pas sous Windows : utilisez `runserver` en développement.
`gunicorn.conf.py` charge Django une seule fois (`preload_app`) : une seule inscription Eureka, quel que soit le nombre de workers.
```bash
docker build -t weather-insights-service .
docker run -p 8000:8000 --env-file .env -e DB_HOST=host.docker.internal -e EUREKA_INSTANCE_HOST=host.docker.internal weather-insights-service
```
Dans `docker-compose.yml`, utilisez le nom du service pour `DB_HOST` (conteneur `mysql-insights`) et pour `EUREKA_INSTANCE_HOST` (`weather-insights-service`).

## Dépannage

| Symptôme | Cause probable |
|---|---|
| `Can't connect to MySQL server` | MySQL arrêté, ou `DB_HOST`, `DB_PORT`, `DB_PASSWORD` incorrects dans `.env` |
| `Unknown database 'insights_db'` | Base non créée (`CREATE DATABASE insights_db …`) |
| `Access denied for user` | Mauvais `DB_USER` / `DB_PASSWORD` |
| `no such table` ou `doesn't exist` | `python manage.py migrate` non lancé |
| Liste de règles vide | `python manage.py seed_rules` non lancé |
| 404 sur `/api/insights/rules/` | Pas de barre finale : utilisez `/api/insights/rules` |
| Pas d'enregistrement dans Eureka | Serveur Eureka arrêté, mauvaise `EUREKA_SERVER`, ou service lancé par `migrate`/`test` |
| Eureka affiche le service mais la Gateway ne le joint pas | `EUREKA_INSTANCE_HOST` inaccessible depuis la Gateway, ou `SERVICE_PORT` différent du port réel |
| 401 / 403 | Jeton absent, expiré ou sans le rôle requis |
