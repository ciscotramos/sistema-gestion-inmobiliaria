#!/bin/bash
# Comprueba que el Master y la Replica tienen las mismas tablas, que lo escrito en el
# Master llega a la Replica y que la Replica rechaza escrituras.
set -euo pipefail
cd "$(dirname "$0")/.."
source .env 2>/dev/null || true
DB=${DB_NAME:-inmobiliaria_db}
M() { docker exec -i -e MYSQL_PWD="$DB_PASSWORD" inmobiliaria-master mysql -uroot -N "$DB" "$@"; }
R() { docker exec -i -e MYSQL_PWD="${DB_PASSWORD_REPLICA:-$DB_PASSWORD}" inmobiliaria-replica mysql -uroot -N "$DB" "$@"; }
tablas() { "$1" -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$DB'" 2>/dev/null || echo 0; }

for i in $(seq 1 30); do
  [ "$(tablas M)" = "$(tablas R)" ] && [ "$(tablas M)" -gt 0 ] && break
  sleep 2
done
echo "Tablas en el Master:  $(tablas M)"
echo "Tablas en la Replica: $(tablas R)"
[ "$(tablas M)" = "$(tablas R)" ] || { echo "FALLO: la Replica no tiene las mismas tablas."; exit 1; }

M -e "INSERT INTO caracteristicas (nombre, categoria) VALUES ('__prueba_replicacion__', 'Interior')"
sleep 2
n=$(R -e "SELECT COUNT(*) FROM caracteristicas WHERE nombre='__prueba_replicacion__'")
M -e "DELETE FROM caracteristicas WHERE nombre='__prueba_replicacion__'"
[ "$n" = "1" ] && echo "OK: la escritura en el Master llegó a la Replica." || { echo "FALLO: no se replicó."; exit 1; }

if R -e "INSERT INTO caracteristicas (nombre, categoria) VALUES ('__x__', 'Interior')" 2>/dev/null; then
  echo "FALLO: la Replica aceptó una escritura."; exit 1
fi
echo "OK: la Replica es de solo lectura (super_read_only)."
