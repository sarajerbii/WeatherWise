-- Exécuté une seule fois, au premier démarrage du conteneur MySQL.
-- L'utilisateur « weatherwise » et location_db sont créés par l'image (variables MYSQL_USER et MYSQL_DATABASE).
CREATE DATABASE IF NOT EXISTS preferences_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS insights_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON preferences_db.* TO 'weatherwise'@'%';
GRANT ALL PRIVILEGES ON insights_db.* TO 'weatherwise'@'%';
