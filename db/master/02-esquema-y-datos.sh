#!/bin/bash
# Se ejecuta una sola vez, al crear el volumen del Master: esquema y datos iniciales.
#
# schema_v1.sql y data.sql se cargan con el cliente en latin1 porque así se creó la
# base del equipo y OperacionEstadoConverter depende de esa codificación del CHECK
# chk_operaciones_estado. Los scripts del módulo de incidentes se cargan en utf8mb4.
set -euo pipefail
DB=${MYSQL_DATABASE:-inmobiliaria_db}
cargar() {
  echo "Cargando $1 ($2)"
  mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set="$2" "$DB" < "/esquema/$1"
}
cargar schema_v1.sql latin1
cargar data.sql latin1
cargar schema_tickets.sql utf8mb4
cargar data_tickets.sql utf8mb4
echo "Tablas creadas: $(mysql -N -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$DB'")"
