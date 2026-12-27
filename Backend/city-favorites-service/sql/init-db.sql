-- À exécuter une seule fois avec l'utilisateur root de MySQL
CREATE DATABASE IF NOT EXISTS location_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'city_user'@'%' IDENTIFIED BY 'city_pass';
GRANT ALL PRIVILEGES ON location_db.* TO 'city_user'@'%';
FLUSH PRIVILEGES;
