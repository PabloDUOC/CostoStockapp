#!/bin/bash
# Se ejecuta solo la primera vez que se crea el contenedor de MySQL.
# Crea una base de datos y un usuario para CADA microservicio (base de datos por servicio).
set -e
mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE DATABASE IF NOT EXISTS usuarios_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ofertas_db  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'usuarios_user'@'%' IDENTIFIED BY '${USUARIOS_DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'ofertas_user'@'%'  IDENTIFIED BY '${OFERTAS_DB_PASSWORD}';
GRANT ALL PRIVILEGES ON usuarios_db.* TO 'usuarios_user'@'%';
GRANT ALL PRIVILEGES ON ofertas_db.*  TO 'ofertas_user'@'%';
FLUSH PRIVILEGES;
SQL
