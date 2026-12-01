-- Schéma créé automatiquement par Hibernate (ddl-auto=update).
-- Donné ici à titre de référence (rapport, soutenance).
USE location_db;

CREATE TABLE city (
  id        BIGINT       NOT NULL AUTO_INCREMENT,
  name      VARCHAR(120) NOT NULL,
  country   VARCHAR(120) NOT NULL,
  latitude  DOUBLE       NOT NULL,
  longitude DOUBLE       NOT NULL,
  timezone  VARCHAR(60),
  PRIMARY KEY (id),
  CONSTRAINT uk_city_name_country UNIQUE (name, country),
  INDEX idx_city_name (name)
);

CREATE TABLE favorite_city (
  id       BIGINT       NOT NULL AUTO_INCREMENT,
  user_id  VARCHAR(64)  NOT NULL,   -- claim "sub" du JWT Keycloak (pas de clé étrangère vers un autre service)
  city_id  BIGINT       NOT NULL,
  alias    VARCHAR(100),
  added_at DATETIME(6)  NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_favorite_user_city UNIQUE (user_id, city_id),   -- évite les doublons (409)
  CONSTRAINT fk_favorite_city FOREIGN KEY (city_id) REFERENCES city (id),
  INDEX idx_favorite_user (user_id)
);
