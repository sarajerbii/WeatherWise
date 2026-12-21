# Intégration du front avec les microservices WeatherWise

Ce document dit exactement quels endpoints le front appelle, lesquels ont été **vérifiés dans le code
des services** (✅), lesquels sont **supposés** et à confirmer avec leur responsable (⚠), et lesquels
sont **à ajouter** côté backend (➕).

## 1. Lancer l'ensemble

| Ordre | Composant | Port |
|---|---|---|
| 1 | MongoDB, PostgreSQL, MySQL, RabbitMQ, MailHog (services Windows) | 27017, 5432, 3306, 5672, 1025/8025 |
| 2 | Keycloak (realm `weatherwise`, fichier `keycloak/weatherwise-realm.json` de `keycloak.zip`) | 8180 |
| 3 | Eureka Server | 8761 |
| 4 | Weather-Data (8081), Weather-Alert (8083), City-Favorites (8084), Air-Quality (8087), User-Preferences (8085), Trip-Planner (8086), Weather-Insights (8000) | — |
| 5 | API Gateway | 8080 |
| 6 | Front : `npm install` puis `npm start` | 4200 |

- Le front appelle `/api/...` sur sa propre origine. En développement, `proxy.conf.json` redirige `/api`
  vers la passerelle `http://localhost:8080` : **aucune configuration CORS n'est nécessaire**.
- Keycloak est appelé directement par le navigateur (`http://localhost:8180`). Le client public
  `weatherwise-frontend` (PKCE S256) du `keycloak.zip` accepte `http://localhost:4200/*`.
- Sans backend : `npm run start:demo` (données simulées au même format que les vrais services).

## 2. Routes de la passerelle à déclarer

`/api/weather/**` → 8081 · `/api/alerts/**` → 8083 · `/api/cities/**` → 8084 · `/api/preferences/**` → 8085 ·
`/api/trips/**` → 8086 · `/api/air-quality/**` → 8087 · `/api/insights/**` → Weather-Insights.
La route `/api/forecast/**` n'existe plus : les prévisions sont dans Weather-Data (`/api/weather/forecasts`).
La passerelle doit **transmettre l'en-tête `Authorization`** (comportement par défaut).

## 3. Contrats utilisés par le front

### Weather-Data-Service
| Appel du front | Endpoint | État |
|---|---|---|
| Météo actuelle d'une ville | `GET /api/weather/observations?cityId=&page=0&size=1` → `PagedModel{content[]}` | ✅ |
| Historique | `GET /api/weather/observations?cityId=&from=&to=&size=500` | ✅ |
| Prévisions horaires / journalières | `GET /api/weather/forecasts?cityId=&granularity=HOURLY\|DAILY&from=&to=` | ✅ |
| Comparaison de deux jours | calculée dans le front à partir de deux appels `forecasts` | ✅ |
| Actualiser une ville | `POST /api/weather/refresh` `{cityId, name, latitude, longitude}` | ➕ voir §4 |

Sans l'endpoint ➕, tout fonctionne pour les villes déjà mises en cache par l'événement `favorite.added`.
Pour une ville jamais ajoutée en favori, l'écran affiche « Aucune observation » (le front tente d'abord le refresh).

### City-Favorites-Service ✅
`GET /api/cities/search?name=` (liste) · `GET /api/cities/search?lat=&lon=` (une ville) · `GET /api/cities/{id}` ·
`GET /api/cities` · `GET|POST /api/cities/favorites` · `PUT|DELETE /api/cities/favorites/{id}`.
Les favoris contiennent `activeAlert` (rempli par l'événement RabbitMQ `alert.triggered` de Weather-Alert).

### Weather-Alert-Service ✅
`POST|GET /api/alerts/rules` · `GET|PUT|DELETE /api/alerts/rules/{id}` · `GET /api/alerts?status=` ·
`PATCH /api/alerts/{id}/status` · `GET /api/alerts/notifications` · `GET /api/alerts/admin/all` (ADMIN).
`cityName` est obligatoire dans une règle ; `notificationEmail` est facultatif (sinon l'e-mail du JWT est utilisé).
Paramètres : `TEMPERATURE, WIND_SPEED, PRECIPITATION, HUMIDITY, AIR_QUALITY_INDEX, PM25, PM10, O3, NO2, SO2, CO`.

### Air-Quality-Service
- ✅ `GET /api/air-quality/city/{cityId}/current` (contrat utilisé par Weather-Alert)
- ⚠ `GET /api/air-quality/city/{cityId}/history?from=&to=` (graphique d'historique)
- ⚠ `POST /api/air-quality/city/{cityId}/refresh` (bouton « actualiser »)

Si ces deux routes ⚠ ont un autre nom, modifier uniquement `src/app/services/air-quality.service.ts`.
Les polluants `PM2_5` sont affichés `PM2.5` ; le conseil de santé est calculé dans le front à partir de l'indice.

### Weather-Insights-Service (Django) ✅
`POST /api/insights/comfort` · `POST /api/insights/risk` · `GET /api/insights/recommendations?city=` ·
`GET|POST|PUT|DELETE /api/insights/rules` (ADMIN). Le type d'activité n'existe pas côté service : le filtre est ignoré.

### Non vérifiés (services non fournis) ⚠
- **User-Preferences** : `GET|PUT /api/preferences/me`, `PATCH /api/preferences/me/notifications`
  (champs `temperatureUnit, windSpeedUnit, language, notificationChannel, notificationsEnabled`).
- **Trip-Planner** : `/api/trips`, `/api/trips/{id}/stops`, `/api/trips/{id}/summary`.
- **Administration des utilisateurs** : `GET /api/admin/users` et `PUT /api/admin/users/{id}/roles`.
  Cette route n'est pas dans la liste des routes du rapport ; sans elle l'onglet « Utilisateurs » reste vide.

Ces trois services gardent le contrat d'origine du front : à comparer avec le code de leurs responsables.

## 4. À ajouter dans Weather-Data-Service (≈ 25 lignes)

```java
// dto/RefreshRequest.java
public record RefreshRequest(@NotNull Long cityId, String name,
                             @NotNull Double latitude, @NotNull Double longitude) {}

// WeatherCacheService : nouvelle méthode (réutilise le traitement de favorite.added)
public boolean refreshCity(RefreshRequest r) {
    String name = r.name() != null ? r.name() : "ville " + r.cityId();
    return cacheWeatherForFavorite(new FavoriteAddedEvent(
            UUID.randomUUID().toString(), null, r.cityId(), name, r.latitude(), r.longitude()));
}

// controller/RefreshController.java
@RestController
@RequestMapping("/api/weather")
public class RefreshController {
    private final WeatherCacheService cacheService;
    public RefreshController(WeatherCacheService cacheService) { this.cacheService = cacheService; }

    @PostMapping("/refresh")
    public Map<String, Object> refresh(@Valid @RequestBody RefreshRequest r) {
        cacheService.refreshCity(r);
        return Map.of("status", "OK", "message", "Météo actualisée", "acceptedAt", Instant.now().toString());
    }
}

// GlobalExceptionHandler : Open-Meteo indisponible -> 503 au lieu de 500
@ExceptionHandler(org.springframework.web.client.RestClientException.class)
public ResponseEntity<Map<String, Object>> upstreamDown(RestClientException e) {
    return ResponseEntity.status(503).body(Map.of("status", 503, "error", "API météo externe indisponible"));
}
```
Comme `cacheWeatherForFavorite` publie ensuite `weather.updated`, un refresh déclenche aussi l'évaluation des alertes.

## 5. Points d'attention

1. **PRECIPITATION** : Weather-Alert compare la valeur à `precipitationAmount` (mm) alors que les écrans
   et Weather-Insights parlent de probabilité (%). Mettre d'accord les deux équipes sur l'unité.
2. **Identifiants** : les `cityId` viennent de City-Favorites (Tunis=1, Sfax=2, Sousse=3, Paris=4, Rome=5 avec
   le `DataLoader` d'Aziz). Sara doit utiliser les mêmes dans ses règles.
3. **Dates** : Weather-Alert renvoie des `LocalDateTime` sans fuseau ; Weather-Data renvoie des `Instant` (UTC).
4. **Ville inconnue** : le front affiche l'erreur 404 du service City-Favorites (« Ville introuvable »).

## 6. Ce qui a été testé

- Compilation Angular (`ng build`, vérification stricte des templates) : OK.
- 10 écrans parcourus dans un navigateur en mode démo (dont les vrais services Angular et leurs conversions
  de données, alimentés par des réponses au format exact des DTO des microservices) : aucune erreur.
- **Non testé** : connexion réelle à Keycloak, passerelle et microservices démarrés (je n'y ai pas accès).
