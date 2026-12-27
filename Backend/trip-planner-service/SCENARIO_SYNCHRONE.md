# WeatherWise : scénario de communication synchrone (REST / JSON)

## 1. Scénario
L'utilisateur consulte un voyage vers Sousse. Trip-Planner-Service interroge les autres microservices, attend chaque réponse, puis renvoie un résumé complet. Les appels utilisent **OpenFeign** et les services sont trouvés **par leur nom dans Eureka** (aucune URL en dur). Aucun service n'accède à la base d'un autre.

## 2. Responsabilités
| Membre | Service | Port | Base | Rôle dans le scénario |
|---|---|---|---|---|
| Wissem Rezgui | trip-planner-service | 8086 | PostgreSQL | **Producer logique** : initie les requêtes, agrège |
| Nadine Rahal | weather-data-service | 8081 | MongoDB | prévisions et observations |
| Sarra Jerbi | weather-alert-service | 8083 | PostgreSQL | alertes actives |
| Mohamed Aziz Sakouhi | city-favorites-service | 8084 | MySQL | informations de ville |
| Khawla Najai | air-quality-service | 8087 | MongoDB | **Consumer logique** de la demande, fournit l'AQI |
| Django | weather-insights-service | 8000 | MySQL | confort, risque, recommandations |

« Producer » et « Consumer » désignent ici des rôles logiques en HTTP. Ce scénario n'utilise pas RabbitMQ.

## 3. Diagramme de séquence
```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant T as Trip-Planner (Wissem)
    participant C as City & Favorites (Aziz)
    participant W as Weather-Data (Nadine)
    participant A as Weather-Alert (Sarra)
    participant Q as Air-Quality (Khawla)
    participant I as Weather-Insights
    U->>T: GET /api/trips/{id}/full-summary
    T->>T: lit le voyage et ses étapes (planner_db)
    loop chaque étape
        T->>C: GET /api/cities/search?name=Sousse
        C-->>T: ville (id)
        T->>W: GET /api/weather/forecasts?cityId&granularity=DAILY&from&to
        W-->>T: prévisions
        T->>W: GET /api/weather/observations?cityId&size=1
        W-->>T: dernière observation (humidité)
        T->>A: GET /api/alerts/internal/active?city=Sousse
        A-->>T: alertes actives
        T->>Q: GET /api/air-quality/city/{cityId}/current
        Q-->>T: AQI, catégorie, polluants
        T->>I: POST /api/insights/analyze
        I-->>T: confort, risque, recommandations
    end
    T-->>U: 200 résumé complet (JSON)
```
La ville est demandée **en premier** (et non la météo) parce que la météo et la qualité de l'air exigent son identifiant `cityId`. Si l'étape a déjà un `cityId`, l'appel est `GET /api/cities/{id}`.

## 4. Gestion des erreurs
Timeouts : connexion 3 s, lecture 5 s. Un service en panne ne bloque pas la réponse : sa section porte un statut.

| Statut | Sens |
|---|---|
| OK | données reçues |
| NO_DATA | le service répond mais n'a rien |
| NOT_FOUND | ville ou ressource introuvable |
| UNAUTHORIZED | 401 / 403 |
| TIMEOUT | pas de réponse à temps |
| UNAVAILABLE | service arrêté ou absent d'Eureka |
| BAD_RESPONSE | JSON illisible |
| ERROR | autre erreur HTTP |
| SKIPPED | appel impossible faute de données |

Un voyage inexistant ou appartenant à un autre utilisateur renvoie toujours 404.

Limites : les alertes sont celles **actives maintenant** et l'AQI est la **dernière mesure**, pas des prévisions pour les dates du voyage. L'humidité envoyée à Insights vient de la dernière observation.

## 5. Exemple (format de la réponse, valeurs illustratives)
Requête : `GET /api/trips/25/full-summary` avec `Authorization: Bearer <jeton>`.
```json
{
  "tripId": 25, "title": "Sousse", "startDate": "2026-12-24", "endDate": "2026-12-26",
  "destinations": [{
    "stopId": 7, "destination": "Sousse", "arrivalDate": "2026-12-24", "departureDate": "2026-12-26",
    "cityInformation": {"status": "OK", "message": null,
      "data": {"id": 3, "name": "Sousse", "country": "Tunisie", "latitude": 35.8256, "longitude": 10.6084, "timezone": "Africa/Tunis"}},
    "weather": {"status": "OK", "message": null, "data": {
      "forecasts": [{"period": {"startTime": "2026-12-24T00:00:00Z", "endTime": "2026-12-25T00:00:00Z", "granularity": "DAILY"},
        "temperatureMin": 12, "temperatureMax": 19, "precipitationProbability": 10, "precipitationAmount": 0, "windSpeed": 20, "condition": "Ensoleillé"}],
      "currentObservation": {"observedAt": "2026-12-21T09:00:00Z", "temperature": 16, "humidity": 60, "windSpeed": 15, "description": "Clair"}}},
    "alerts": {"status": "OK", "message": null, "data": []},
    "airQuality": {"status": "OK", "message": null, "data": {"cityId": 3,
      "airQualityIndex": {"aqiValue": 45, "category": "GOOD", "dominantPollutant": "PM2_5"},
      "pollutants": [{"type": "PM2_5", "value": 12, "unit": "µg/m³"}]}},
    "insights": {"status": "OK", "message": null, "data": {"comfortIndex": 15.5, "riskLevel": "LOW", "recommendations": []}}
  }]
}
```
Corps envoyé à Insights :
```json
{"cityId": 3, "city": "Sousse", "temperature": 15.5, "humidity": 60, "windSpeed": 20, "precipitationProbability": 10}
```

## 6. Corrections des endpoints existants
`/summary`, `/weather` et `/recommendations` appelaient des routes qui ne correspondent pas aux services :
- `/api/weather/forecast?city=` n'existe pas : la route est `/api/weather/forecasts?cityId=`.
- `POST /api/insights/recommendations` est un CRUD (réponse 400 vérifiée) : l'analyse est `POST /api/insights/analyze`.
- `application.properties` donnait au service le nom `trip planner` au lieu de `trip-planner-service`.

## 7. Tests
**Exécutés**
- 11 vérifications de la logique (ordre des appels, mesures envoyées, 404, 503, timeout, JSON illisible, 401, jeton), avec des **services simulés** et des doublures des annotations Spring.
- Vrai Weather-Insights (Django, SQLite) : le corps `analyze` renvoie 200, l'ancien appel renvoie 400.

**Non exécutés** : compilation Maven du projet Spring, tests JUnit, appels réels entre services via Eureka, Keycloak et Gateway.

À faire sur la machine :
```powershell
cd trip-planner-service
mvn clean test
```

## 8. Lancement
1. Démarrer PostgreSQL, MySQL, MongoDB et Keycloak (port 8180).
2. Dans cet ordre, avec `mvn spring-boot:run` dans chaque dossier : Eureka (`eurika`, 8761), city-favorites, weather-data, weather-alert, air-quality.
3. Insights : `pip install -r requirements.txt`, `python manage.py migrate`, `python manage.py seed_rules`, `python manage.py runserver 8000`.
4. trip-planner : `mvn spring-boot:run` (puis Gateway, port 8088, si besoin).
5. Vérifier sur http://localhost:8761 que tous les services sont UP.

Utiliser les versions des services qui contiennent la sécurité Keycloak, **sans** le profil `dev` pour la démonstration.

## 9. Données de démonstration (jeton ADMIN)
La ville Sousse est créée par le DataLoader. Il faut ensuite, pour son `cityId` :
- une prévision `DAILY` par jour du séjour : `POST /api/weather/forecasts` ;
- une observation : `POST /api/weather/observations` ;
- une mesure d'air : `POST /api/air-quality/city/{cityId}/refresh?latitude=35.8256&longitude=10.6084&cityName=Sousse`.

Puis créer le voyage (`POST /api/trips`), l'étape (`POST /api/trips/{id}/stops`, `cityName`: "Sousse") et appeler `GET /api/trips/{id}/full-summary`.

Test de panne : arrêter air-quality et rappeler l'URL. La section `airQuality` doit indiquer un échec et les autres rester remplies.
