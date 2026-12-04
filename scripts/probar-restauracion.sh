#!/bin/bash
# Restaura un respaldo en un MySQL nuevo y lo verifica: es el "0 errores" de la regla 3-2-1-1-0
# (ISO/IEC 27001:2022 A.8.13: las copias deben probarse con regularidad).
#
#   ./scripts/probar-restauracion.sh respaldo.sql.gz      (junto a él debe estar respaldo.sql.gz.sha256)
#
# Variables opcionales:
#   CONTEOS_ESPERADOS          archivo con filas por tabla que el resultado debe igualar
#   TABLAS_ESPERADAS           número de tablas esperado (por defecto, las del archivo de conteos o 16)
#   CONSERVAR=1                no borra el servidor restaurado (restauración real, no solo prueba)
#   DESTINO                    nombre del contenedor (por defecto inmobiliaria-restauracion)
#   IMAGEN_RESTAURACION        imagen del servidor nuevo (por defecto mysql:8.0-debian)
#   RED_DOCKER                 red a la que se une el servidor nuevo (inmobiliaria_default para que lo vea el backend)
#   CLAVE_DESTINO              clave root del servidor restaurado (si no, se genera una al azar)
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/lib-respaldo.sh

COMPLETO=${1:?Indica el respaldo .sql.gz a restaurar}
[ -f "$COMPLETO" ] || { echo "FALLO: no existe $COMPLETO"; exit 1; }
DESTINO=${DESTINO:-inmobiliaria-restauracion}
PW=${CLAVE_DESTINO:-$(openssl rand -hex 12)}
fallo() { echo "FALLO: $1"; exit 1; }
if [ -n "${TABLAS_ESPERADAS:-}" ]; then ESPERADAS=$TABLAS_ESPERADAS
elif [ -n "${CONTEOS_ESPERADOS:-}" ]; then ESPERADAS=$(wc -l < "$CONTEOS_ESPERADOS" | tr -d ' ')
else ESPERADAS=16; fi

inicio=$(date +%s)
echo "Respaldo a restaurar: $COMPLETO"
(cd "$(dirname "$COMPLETO")" && sha256sum -c "$(basename "$COMPLETO").sha256") || fallo "la suma SHA-256 no coincide (respaldo alterado o corrupto)"

docker rm -f "$DESTINO" >/dev/null 2>&1 || true
[ "${CONSERVAR:-0}" = 1 ] || trap 'docker rm -f "$DESTINO" >/dev/null 2>&1 || true' EXIT
# Imagen Debian: trae mysqlcheck, que la imagen mysql:8.0 (Oracle Linux) del compose no incluye.
docker run -d --name "$DESTINO" ${RED_DOCKER:+--network "$RED_DOCKER"} -e MYSQL_ROOT_PASSWORD="$PW" "${IMAGEN_RESTAURACION:-mysql:8.0-debian}" \
  --skip-log-bin --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci >/dev/null
for i in $(seq 1 60); do
  docker exec -e MYSQL_PWD="$PW" "$DESTINO" mysqladmin ping -h127.0.0.1 -uroot --silent 2>/dev/null && break
  sleep 2
done
docker exec -e MYSQL_PWD="$PW" "$DESTINO" mysqladmin ping -h127.0.0.1 -uroot --silent >/dev/null 2>&1 || fallo "el servidor temporal no arrancó"
echo "OK: servidor nuevo '$DESTINO' disponible ($(( $(date +%s) - inicio )) s)."

gunzip -c "$COMPLETO" | sql "$DESTINO" "$PW"
echo "OK: respaldo completo cargado."

# Verificaciones: estructura, integridad y datos
tablas=$(sql "$DESTINO" "$PW" -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$DB' AND table_type='BASE TABLE'")
[ "$tablas" = "$ESPERADAS" ] || fallo "se esperaban $ESPERADAS tablas y hay $tablas"
echo "OK: $tablas tablas restauradas."

revision=$(docker exec -e MYSQL_PWD="$PW" "$DESTINO" mysqlcheck -uroot --databases "$DB" 2>&1 || true)
revisadas=$(echo "$revision" | grep -cE "^$DB\." || true)
malas=$(echo "$revision" | grep -E "^$DB\." | grep -v 'OK$' || true)
if [ -n "$malas" ] || [ "$revisadas" != "$ESPERADAS" ]; then
  echo "Salida de mysqlcheck:"; echo "$revision" | sed 's/^/  /'
  fallo "mysqlcheck: $revisadas tablas revisadas (se esperaban $ESPERADAS) o con problemas"
fi
echo "OK: mysqlcheck revisó $revisadas tablas sin errores de integridad."

conteos_tablas "$DESTINO" "$PW" > "${TMPDIR:-/tmp}/conteos_restaurado.txt"
echo "Filas por tabla en el servidor restaurado:"; sed 's/^/  /' "${TMPDIR:-/tmp}/conteos_restaurado.txt"
if [ -n "${CONTEOS_ESPERADOS:-}" ]; then
  diff -u "$CONTEOS_ESPERADOS" "${TMPDIR:-/tmp}/conteos_restaurado.txt" || fallo "los datos restaurados no coinciden con los esperados"
  echo "OK: las filas de las $ESPERADAS tablas coinciden con las del momento previo al desastre."
fi

fin=$(( $(date +%s) - inicio ))
echo "RESTAURACION_OK  tiempo_total_s=$fin"
[ "${CONSERVAR:-0}" = 1 ] && echo "Servidor conservado: $DESTINO (usuario root, clave = CLAVE_DESTINO)."
exit 0
