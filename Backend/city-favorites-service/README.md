# City & Favorites-Service

Microservice WeatherWise : recherche de villes et favoris des utilisateurs.
Spring Boot · Spring Data JPA · MySQL (`location_db`) · Eureka client · port 8084.

## Mise en route

1. Lancer MySQL (Docker) :
   `docker run --name mysql-weatherwise -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -d mysql:8`
   (ou utiliser un MySQL local : XAMPP, WAMP, MySQL Workbench...)
2. Créer la base et l'utilisateur : exécuter `sql/init-db.sql`
   `docker exec -i mysql-weatherwise mysql -uroot -proot < sql/init-db.sql`
3. Démarrer Eureka (port 8761), puis ce service.
4. Les tables `city` et `favorite_city` sont créées automatiquement (voir `sql/schema-reference.sql`),
   et 5 villes sont insérées au premier démarrage (`DataLoader`).
5. Tester avec `requests.http`.

Identifiants : variables d'environnement `DB_USERNAME` / `DB_PASSWORD`
(valeurs par défaut de développement : `city_user` / `city_pass`).

## API

| Méthode | Endpoint | Codes |
|---|---|---|
| GET | /api/cities/search?name= | 200, 400 |
| GET | /api/cities/search?lat=&lon= | 200, 400, 404 |
| GET | /api/cities/{id} | 200, 404 |
| GET | /api/cities/favorites | 200 |
| POST | /api/cities/favorites | 201, 400, 404, 409 |
| PUT | /api/cities/favorites/{id} (alias) | 200, 400, 404 |
| DELETE | /api/cities/favorites/{id} | 204, 404 |
| GET / POST | /api/cities | 200 / 201, 400, 409 |
| PUT / DELETE | /api/cities/{id} | 200, 400, 404, 409 / 204, 404, 409 |

Temporaire : l'utilisateur est identifié par l'en-tête `X-User-Id`, en attendant l'intégration de Keycloak
(il sera alors lu dans le claim `sub` du JWT).
