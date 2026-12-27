# WeatherWise — Frontend Angular

Interface web Angular 19 pour la plateforme microservices **WeatherWise** (Spring Cloud Gateway, Keycloak OIDC/PKCE, 6 microservices Spring Boot + 1 microservice Django).

## Architecture & Configuration

- **API Gateway** : `http://localhost:8088` (point d'entrée unique `/api/**`)
- **Keycloak** : `http://localhost:8180` — Realm `weatherwise` — Client public `weatherwise-frontend` (Authorization Code + PKCE)
- **Rôles** : `USER` et `ADMIN`
- **Export Realm** : `keycloak/weatherwise-realm.json` (sans secret)

## Installation et lancement

```bash
cd Frontend
npm install
npm start            # http://localhost:4200 (connecté à Gateway 8088 & Keycloak 8180)
```

### Mode local : City & Favorites-Service réel (sans Keycloak ni passerelle)

Utile tant que la passerelle et Keycloak ne sont pas prêts. L'authentification est simulée (bouton de connexion),
les appels `/api/cities/**` sont envoyés au **vrai** microservice via le proxy de développement (`proxy.local.conf.json`),
les autres modules restent simulés.

1. Démarrer MySQL (base `location_db`) puis `city-favorites-service` (port 8084).
2. Dans `Frontend/` :
   ```bash
   npm install
   npm run start:local     # http://localhost:4200
   ```
3. Se connecter (session simulée), puis tester **Villes** (recherche, ajout, suppression) et **Favoris** (ajout, renommage, suppression).

L'utilisateur simulé est transmis au service par l'en-tête `X-User-Id`. Avec Keycloak et la passerelle, le service lira le claim `sub` du JWT.
Pour passer d'autres routes en « réel », ajoutez-les dans `liveRoutes` (`src/environments/environment.local.ts`) et leur cible dans `proxy.local.conf.json`.

### Mode démonstration isolé (sans backend démarré)

```bash
npm run start:demo   # Active environment.demo.ts + demoMockInterceptor
```

### Build de production & Conteneur Nginx

```bash
npm run build
docker build -t weatherwise-frontend .
docker run -p 4200:80 weatherwise-frontend
```
