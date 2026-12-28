# Realm Keycloak `weatherwise`

`weatherwise-realm.json` est l'export importé automatiquement au premier démarrage (copie de `Backend/docker/keycloak/`, vérifiée par la CI).

- **Rôles** : `USER`, et `ADMIN` qui hérite de `USER`.
- **Clients** : `weatherwise-frontend` (public, Authorization Code + PKCE), `gateway` (jetons de test), et un compte de service par microservice (Client Credentials).
- **Comptes de test** : `demo-user` (USER) et `demo-admin` (ADMIN).
- Les mots de passe et secrets sont des variables `${...}`, remplies depuis `Backend/.env` : le fichier n'en contient aucun.
