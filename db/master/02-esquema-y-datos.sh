#!/bin/bash
# Se ejecuta una sola vez, al crear el volumen del Master: esquema y datos iniciales.
# Los scripts son UTF-8 y se cargan en utf8mb4 para que las tildes queden correctas.
set -euo pipefail
DB=${MYSQL_DATABASE:-inmobiliaria_db}
cargar() {
  echo "Cargando $1 ($2)"
  mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set="$2" "$DB" < "/esquema/$1"
}
cargar schema_v1.sql utf8mb4
cargar data.sql utf8mb4
cargar schema_tickets.sql utf8mb4
cargar data_tickets.sql utf8mb4
echo "Tablas creadas: $(mysql -N -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$DB'")"
