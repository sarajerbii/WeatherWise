-- Base complementary pour weather-insights-service (location_db est creee par MYSQL_DATABASE)
CREATE DATABASE IF NOT EXISTS insights_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'insights_user'@'%' IDENTIFIED BY 'insights_pass';
GRANT ALL PRIVILEGES ON insights_db.* TO 'insights_user'@'%';

CREATE DATABASE IF NOT EXISTS preferences_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'preferences_user'@'%' IDENTIFIED BY 'preferences_pass';
GRANT ALL PRIVILEGES ON preferences_db.* TO 'preferences_user'@'%';

FLUSH PRIVILEGES;
