#!/bin/bash
# Conecta la Replica al Master con GTID (auto-posición), la deja en solo lectura
# y espera a que los dos hilos de replicación estén activos.
set -euo pipefail
export MYSQL_PWD="$REPLICA_ROOT_PASSWORD"
R="mysql -h mysql-replica -uroot"

if $R -e "SHOW REPLICA STATUS\G" 2>/dev/null | grep -q "Replica_IO_Running"; then
  echo "La replicación ya estaba configurada."
else
  $R -e "
    CHANGE REPLICATION SOURCE TO
      SOURCE_HOST='mysql-master', SOURCE_PORT=3306,
      SOURCE_USER='replicador', SOURCE_PASSWORD='$REPLICATION_PASSWORD',
      SOURCE_AUTO_POSITION=1, GET_SOURCE_PUBLIC_KEY=1;
    START REPLICA;"
fi

# Solo lectura persistente; los hilos de replicación sí pueden escribir.
$R -e "SET PERSIST read_only=ON; SET PERSIST super_read_only=ON;"

for i in $(seq 1 60); do
  estado=$($R -e "SHOW REPLICA STATUS\G")
  io=$(echo "$estado" | awk '/Replica_IO_Running:/{print $2}')
  sqlh=$(echo "$estado" | awk '/Replica_SQL_Running:/{print $2}')
  if [ "$io" = "Yes" ] && [ "$sqlh" = "Yes" ]; then
    echo "Replicación activa (IO=$io, SQL=$sqlh)."
    exit 0
  fi
  sleep 2
done
echo "La replicación no se activó:"
$R -e "SHOW REPLICA STATUS\G" | grep -E "Last_(IO|SQL)_Error|Running"
exit 1
