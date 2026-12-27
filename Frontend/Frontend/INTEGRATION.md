# Intégration du front avec les microservices WeatherWise

Ce document liste les endpoints appelés par le front. Ils ont été vérifiés dans le code des services.

## 1. Lancer l'ensemble

| Ordre | Composant | Port |
|---|---|---|
| 1 | MongoDB, PostgreSQL, MySQL, RabbitMQ, MailHog (services Windows) | 27017, 5432, 3306, 5672, 1025/8025 |
| 2 | Keycloak (realm `weatherwise`, fichier `keycloak/weatherwise-realm.json` de `keycloak.zip`) | 8180 |
| 3 | Eureka Server | 8761 |
| 4 | Weather-Data (8081), Weather-Alert (8083), City-Favorites (8084), Air-Quality (8087), User-Preferences (8085), Trip-Planner (8086), Weather-Insights (8000) | — |
| 5 | API Gateway | 8088 |
| 6 | Front : `npm install` puis `npm start` | 4200 |

- Le front appelle `/api/...` sur sa propre origine. En développement, `proxy.conf.json` redirige `/api`
  vers la passerelle `http://localhost:8088` : **aucune configuration CORS n'est nécessaire**.
- Keycloak est appelé directement par le navigateur (`http://localhost:8180`). Le client public
  `weatherwise-frontend` (PKCE S256) du `keycloak.zip` accepte `http://localhost:4200/*`.
- Après le démarrage d'un service, attendre environ 30 secondes : avant, la passerelle répond 500 car elle ne le voit pas encore dans Eureka.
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
| Météo actuelle d'une ville | `GET /api/weather/observations/latest?cityId=` | ✅ |
| Historique | `GET /api/weather/observations?cityId=&from=&to=&size=500` | ✅ |
| Prévisions horaires / journalières | `GET /api/weather/forecasts?cityId=&granularity=HOURLY\|DAILY&from=&to=` | ✅ |
| Comparaison de deux jours | calculée dans le front à partir de deux appels `forecasts` | ✅ |
| Actualiser une ville | `POST /api/weather/refresh` `{cityId}` : observation et prévisions | ✅ voir §4 |

Si l'observation est absente ou date de plus d'une heure, le front demande lui-même l'actualisation puis relit la donnée.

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
- ✅ `GET /api/air-quality/city/{cityId}/history?from=&to=` (heures UTC)
- ✅ `GET /api/air-quality/history?from=&to=` : historique de **toutes** les villes (écran « Historique », avec un filtre par ville)
- ✅ `POST /api/air-quality/city/{cityId}/refresh-auto` (ADMIN)

À la première consultation d'une ville, `/current` va chercher la mesure lui-même : plus besoin de cliquer sur « Actualiser ».
Les polluants `PM2_5` sont affichés `PM2.5` ; le conseil de santé est calculé dans le front à partir de l'indice.

### Weather-Insights-Service (Django) ✅
`POST /api/insights/analyze` (conseils à partir de la météo actuelle) · `POST /api/insights/comfort` · `POST /api/insights/risk` · `GET /api/insights/recommendations?city=` ·
`GET|POST|PUT|DELETE /api/insights/rules` (ADMIN). Le type d'activité n'existe pas côté service : le filtre est ignoré.

### User-Preferences-Service ✅
`GET|PUT|DELETE /api/preferences/me` · `PATCH /api/preferences/me/notifications`. Le front n'a plus de choix de canal :
les alertes s'affichent en pop-up (voir plus bas). La langue choisie (FR, EN, AR) s'applique à toute l'application et suit le compte.

### Trip-Planner-Service ✅
`GET|POST /api/trips` · `DELETE /api/trips/{id}` · `POST /api/trips/{id}/stops` (`cityId` et `cityName`) · `GET /api/trips/{id}/summary`.

Le résumé contient pour chaque étape la météo, le risque, les conseils et la qualité de l'air (`airQuality`, vide si le service air ne répond pas).
La page Voyages est réservée à l'espace utilisateur : un ADMIN ne la voit pas et est renvoyé vers `/admin`.

### Pop-up des alertes
`AlertPopupService` lit `GET /api/alerts?status=ACTIVE` toutes les 20 secondes. Chaque alerte s'affiche une seule fois ; l'interrupteur
« Notifications pop-up » des préférences les coupe. L'application doit être ouverte dans le navigateur.

### Langues
Les textes restent en français dans les écrans (`{{ 'Nouveau voyage' | t }}`) et leurs traductions sont dans
`src/app/core/services/translation.phrases.ts`. Un texte sans traduction s'affiche en français.

### Gestion des mesures (ADMIN)
Page `/admin/measurements`, trois onglets avec liste, ajout, modification et suppression :
- Observations météo : `/api/weather/observations`
- Prévisions : `/api/weather/forecasts`
- Qualité de l'air : `/api/air-quality`

Les prévisions à venir saisies à la main sont remplacées à la prochaine actualisation de la ville.
Une observation ou une mesure d'air ajoutée publie les mêmes événements RabbitMQ qu'une mesure automatique.

### Administration des utilisateurs
`/api/admin/users` n'existe pas dans le backend : les rôles se gèrent dans la console Keycloak.

## 4. Actualisation dans Weather-Data-Service

`RefreshController` reçoit `{cityId}`, lit les coordonnées auprès de City-Favorites (OpenFeign) puis réutilise le traitement de
`favorite.added`. Il publie donc `weather.updated`, ce qui déclenche aussi l'évaluation des alertes.

## 5. Points d'attention

1. **PRECIPITATION** : Weather-Alert compare la valeur à `precipitationAmount` (mm) alors que les écrans
   et Weather-Insights parlent de probabilité (%). Mettre d'accord les deux équipes sur l'unité.
2. **Identifiants** : les `cityId` viennent de City-Favorites (Tunis=1, Sfax=2, Sousse=3, Paris=4, Rome=5 avec
   le `DataLoader` d'Aziz). Sara doit utiliser les mêmes dans ses règles.
3. **Dates** : Weather-Alert renvoie des `LocalDateTime` sans fuseau ; Weather-Data renvoie des `Instant` (UTC).
4. **Ville inconnue** : le front affiche l'erreur 404 du service City-Favorites (« Ville introuvable »).

## 6. Ce qui a été testé

- Compilation Angular (production et démo).
- Parcours dans un navigateur avec Keycloak, la passerelle et les services démarrés : connexion USER et ADMIN, météo,
  prévisions, comparaison, air, favoris, alertes, voyages, conseils, préférences, règles ADMIN.

## 7. Textes affichés

L'interface s'adresse au grand public : pas de route, de port ni de nom de microservice à l'écran. Les détails techniques restent
dans ce document et dans le code. L'état réel des sept services est visible par l'ADMIN dans « État des services »
(`src/app/services/service-status.service.ts`).
