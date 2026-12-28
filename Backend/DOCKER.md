# Lancer WeatherWise avec Docker

Une seule commande démarre tout : les 7 microservices, la Gateway, Eureka, le front, Keycloak, RabbitMQ, les bases, Prometheus et Grafana.
Il ne faut installer que **Docker Desktop** (ni Java, ni Node, ni MySQL).

## 1. Avant de commencer
- Ouvrir Docker Desktop et attendre « Engine running » (environ 7 Go de mémoire libre conseillés).
- Arrêter les services lancés dans IntelliJ, `ng serve` et le Keycloak local : ils utilisent les mêmes ports.
  MySQL, PostgreSQL, MongoDB et RabbitMQ installés sur le PC peuvent rester ouverts.
- Sur un nouveau PC : copier `.env.example` en `.env` et remplacer chaque `a-changer`
  (ou copier votre fichier `.env` par clé USB, jamais par git).

## 2. Démarrer
Depuis le dossier `Backend` :
```powershell
docker compose up -d --build --wait
```
Le premier lancement est long (téléchargements et compilation), les suivants sont rapides.
Quand la commande rend la main, tout est prêt (compter 1 min 30). Si une page affiche une erreur, attendre 10 secondes et réessayer.

## 3. Adresses
| Quoi | Adresse | Compte |
|---|---|---|
| Application | http://localhost:4200 | `demo-admin` ou `demo-user` |
| Gateway (Postman) | http://localhost:8088 | jeton Keycloak |
| Eureka | http://localhost:8761 | aucun |
| Keycloak | http://localhost:8180 | `admin` |
| RabbitMQ | http://localhost:15673 | `weatherwise` |
| E-mails d'alerte | http://localhost:8025 | aucun |
| Swagger des 7 services | http://localhost:8088/swagger-ui.html | jeton Keycloak |
| Grafana | http://localhost:3000 | aucun (lecture), `admin` pour modifier |
| Prometheus | http://localhost:9090 | aucun |

Les mots de passe sont dans `.env`. Les bases et les microservices ne sont pas ouverts sur le PC : tout passe par la Gateway.

Pour Postman : le secret du client `gateway` est dans la console Keycloak (realm weatherwise > Clients > gateway > Credentials).
Si un port est déjà pris, changer sa valeur à la fin de `.env`, puis relancer la commande de démarrage.
Pour le port du front ou de Keycloak, faire ce changement avant le premier démarrage.

Si votre `.env` date d'avant le monitoring, ajouter `GRAFANA_ADMIN_PASSWORD=...` (sinon Compose refuse de démarrer).

## 4. Commandes utiles
```powershell
.\tools\check-stack.ps1
```
Vérifie Eureka, Swagger, 401 sans jeton, 200 et 403.
```powershell
.\tools\get-token.ps1 | Set-Clipboard
```
Copie un jeton USER, à coller dans « Authorize » de Swagger (`-Admin` pour le rôle ADMIN). Il expire après 5 minutes.
```powershell
docker compose up -d --scale weather-data-service=2 --no-recreate
```
Lance une deuxième instance : Eureka affiche les deux et la Gateway répartit les appels.
```powershell
docker compose ps
```
État de chaque conteneur (`healthy` = prêt).
```powershell
docker compose logs -f trip-planner-service
```
Journal d'un service.
```powershell
docker compose up -d --build trip-planner-service
```
Reconstruire un seul service après une modification du code.
```powershell
docker compose stop
```
Arrêter sans rien perdre ; `docker compose up -d` redémarre.
```powershell
docker compose exec mongodb mongosh weather_db
```
Ouvrir une base (exemple : MongoDB).

## 5. Données et mots de passe
Les données sont dans des volumes Docker, séparés des bases installées sur le PC : l'application démarre donc avec des bases neuves.
MySQL, PostgreSQL, RabbitMQ et Keycloak retiennent les mots de passe du **premier** démarrage.
Pour les changer dans `.env` après coup, il faut repartir de zéro avec `docker compose down -v`, qui **efface toutes les données Docker**.

## 6. Comment les conteneurs se parlent
- Un conteneur en appelle un autre par son nom (`mysql`, `eureka`, `rabbitmq`…), jamais par `localhost`.
- Le navigateur voit Keycloak sur `localhost:8180`, les services le voient sur `keycloak:8080`.
  L'émetteur du jeton reste `localhost:8180` ; seules les clés de signature sont lues par le réseau interne.
- `depends_on` avec `healthy` fait attendre les bases, Eureka et Keycloak avant les services qui en ont besoin.
- `weather-insights-consumer` est la même image que `weather-insights-service` : elle écoute RabbitMQ.
