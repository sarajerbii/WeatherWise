# Diagrammes de la version finale

| Fichier | Contenu |
|---|---|
| `Architecture_finale_logique.png` | services, bases, appels OpenFeign et messages RabbitMQ |
| `Architecture_finale_physique.png` | conteneurs, ports et volumes (le monitoring est décrit ci-dessous) |
| `Cas_utilisation_final.png`, `Classes_final.png` | cas d'utilisation et classes |
| `Architecture physique globale.jpg`, `Diagramme de … global.png` | conception de la validation 1 |

## 1. Connexion et contrôle d'accès (401 / 403)

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant F as Front Angular
    participant K as Keycloak
    participant G as API Gateway
    participant A as Weather-Alert
    U->>F: Se connecter
    F->>K: Authorization Code + PKCE
    K-->>F: jeton JWT (rôle USER)
    F->>G: GET /api/alerts sans jeton
    G-->>F: 401
    F->>G: GET /api/alerts + jeton
    G->>G: vérifie signature, émetteur, expiration
    G->>A: requête + jeton (lb://weather-alert-service)
    A->>A: vérifie le jeton et le rôle
    A-->>F: 200
    F->>G: POST /api/alerts/evaluate + jeton USER
    G->>A: requête + jeton
    A-->>F: 403 (réservé à ADMIN)
```

## 2. Résumé complet d'un voyage (synchrone, OpenFeign)

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant G as API Gateway
    participant T as Trip-Planner
    participant E as Eureka
    participant C as City-Favorites
    participant W as Weather-Data
    participant A as Weather-Alert
    participant Q as Air-Quality
    participant I as Weather-Insights
    U->>G: GET /api/trips/1/full-summary + jeton
    G->>T: lb://trip-planner-service
    E-->>T: adresses des services (annuaire en cache)
    loop chaque étape
        T->>C: ville
        C-->>T: identifiant, coordonnées
        T->>W: prévisions et dernière observation
        W-->>T: météo
        T->>A: alertes actives
        A-->>T: alertes
        T->>Q: mesure actuelle
        alt Air-Quality arrêté
            Q--xT: pas de réponse
            T->>T: section marquée UNAVAILABLE
        else
            Q-->>T: AQI
        end
        T->>I: analyse
        I-->>T: confort, risque, conseils
    end
    T-->>U: 200, résumé (partiel si un service manque)
```

## 3. Ajout d'un favori, puis alerte (asynchrone, RabbitMQ)

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant C as City-Favorites
    participant R as RabbitMQ
    participant W as Weather-Data
    participant Q as Air-Quality
    participant P as User-Preferences
    participant A as Weather-Alert
    participant M as E-mail
    U->>C: POST /api/cities/favorites
    C->>R: favorite.added
    C-->>U: 201 (sans attendre les autres services)
    par
        R->>W: favorite.added
        W->>W: récupère la météo de la ville
    and
        R->>Q: favorite.added
        Q->>Q: récupère la qualité de l'air
    and
        R->>P: favorite.added
        P->>P: ville par défaut si aucune
    end
    W->>R: weather.updated
    R->>A: weather.updated
    A->>A: compare aux règles
    opt seuil dépassé
        A->>M: e-mail
        A->>R: alert.triggered
        R->>C: alert.triggered
        C->>C: alerte affichée sur le favori
    end
```

## 4. Supervision

```mermaid
flowchart LR
    S["7 microservices, Gateway, Eureka<br/>/actuator/prometheus"] -->|toutes les 10 s| P[Prometheus :9090]
    R["RabbitMQ :15692"] --> P
    P -->|alertes| L["ServiceIndisponible<br/>ErreursServeur"]
    P --> G[Grafana :3000]
```
