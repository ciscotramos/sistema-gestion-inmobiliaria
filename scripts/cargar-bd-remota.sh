#!/bin/bash
# Carga el esquema y los datos iniciales en un MySQL remoto (por ejemplo, Aiven)
# usando el cliente mysql de la imagen oficial de Docker: no hace falta instalar MySQL.
#
# Uso (Git Bash o Linux, desde la raíz del repositorio):
#   export REMOTO_HOST=mysql-xxxx.aivencloud.com REMOTO_PUERTO=12345
#   export REMOTO_USUARIO=avnadmin REMOTO_CLAVE='...'
#   ./scripts/cargar-bd-remota.sh
#
# Crea la base inmobiliaria_db si no existe y ejecuta, en orden y en utf8mb4:
#   schema_v1.sql, data.sql, schema_tickets.sql y data_tickets.sql.
# ATENCIÓN: schema_v1.sql borra y vuelve a crear las tablas (DROP TABLE IF EXISTS).
set -euo pipefail
cd "$(dirname "$0")/.."
: "${REMOTO_HOST:?Define REMOTO_HOST}"
: "${REMOTO_PUERTO:?Define REMOTO_PUERTO}"
: "${REMOTO_USUARIO:?Define REMOTO_USUARIO}"
: "${REMOTO_CLAVE:?Define REMOTO_CLAVE}"
DB=${REMOTO_BD:-inmobiliaria_db}
SSL=${REMOTO_SSL:-REQUIRED}

mysql_remoto() {
  # MSYS_NO_PATHCONV evita que Git Bash en Windows reescriba las rutas del contenedor
  MSYS_NO_PATHCONV=1 docker run --rm -i -e MYSQL_PWD="$REMOTO_CLAVE" mysql:8.0 \
    mysql -h "$REMOTO_HOST" -P "$REMOTO_PUERTO" -u "$REMOTO_USUARIO" --ssl-mode="$SSL" "$@"
}

echo "Conectando a $REMOTO_HOST:$REMOTO_PUERTO ..."
mysql_remoto -e "SELECT VERSION() AS version_mysql;"
mysql_remoto -e "CREATE DATABASE IF NOT EXISTS \`$DB\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

for f in schema_v1.sql data.sql; do
  echo "Ejecutando $f"
  mysql_remoto --default-character-set=utf8mb4 "$DB" < "backend/$f"
done
for f in schema_tickets.sql data_tickets.sql; do
  echo "Ejecutando $f"
  sed "s/USE inmobiliaria_db;/USE \`$DB\`;/" "backend/$f" | mysql_remoto --default-character-set=utf8mb4 "$DB"
done

echo "Verificación de tildes (debe decir: Juan Carlos Pérez):"
mysql_remoto -N "$DB" --default-character-set=utf8mb4 -e "SELECT nombre FROM usuarios WHERE email='juan.perez@inmobiliaria.com';"
echo "Tablas y filas cargadas:"
mysql_remoto -N "$DB" -e "SELECT table_name, table_rows FROM information_schema.tables WHERE table_schema='$DB' ORDER BY table_name;"
echo "LISTO: base $DB cargada."
