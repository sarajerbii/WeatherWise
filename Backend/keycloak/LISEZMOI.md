# Keycloak commun WeatherWise

## 1. Démarrer Keycloak (depuis ce dossier)
    docker run --name keycloak -p 8180:8080 -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin -v "${PWD}/keycloak:/opt/keycloak/data/import" quay.io/keycloak/keycloak:26.0 start-dev --import-realm

Sans Docker : console Keycloak > Create realm > importer `keycloak/weatherwise-realm.json`.

Une seule instance doit être partagée par les services testés ensemble : chaque import génère ses propres secrets.

## 2. Après l'import
- Clients > air-quality-service > Credentials : copier le secret dans la variable d'environnement KEYCLOAK_CLIENT_SECRET.
- Users : créer `ahmed` (rôle ADMIN) et `amine` (rôle USER), mot de passe non temporaire. Remplir email, prénom et nom.

## 3. Tester avec Postman
Token URL : http://localhost:8180/realms/weatherwise/protocol/openid-connect/token
Client : gateway + son secret (grant Password Credentials pour ahmed ou amine).

| Test | Attendu |
|---|---|
| GET http://localhost:8087/api/air-quality sans jeton | 401 |
| GET avec le jeton de amine | 200 |
| POST avec le jeton de amine | 403 |
| POST avec le jeton de ahmed et un corps valide | 201 |

## 4. Consignes pour chaque membre
- Même issuer-uri : http://localhost:8180/realms/weatherwise
- Dépendance resource server et SecurityConfig avec conversion de `realm_access.roles`
  (copier celle de air-quality-service et adapter les chemins).
- Un service qui appelle un autre service doit envoyer un jeton (voir FeignSecurityConfig).
  Sara en a besoin pour appeler /current, sinon elle recevra 401.
  Pour un nouvel appelant : client confidentiel, Service accounts activé, rôle USER.
- Ne jamais committer un secret.
