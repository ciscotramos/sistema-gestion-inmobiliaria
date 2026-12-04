# Alta disponibilidad y respaldos

Guía de operación de la infraestructura con Docker del Sistema Web de Gestión
Inmobiliaria. Todo se prueba automáticamente en la integración continua
(`.github/workflows/ci.yml`, trabajos *Alta disponibilidad* y *Respaldo automático*).

## 1. Preparar el entorno

```bash
cp .env.example .env
# Editar .env: contraseñas de la base, JWT_SECRET y BACKUP_PASS
openssl rand -base64 48   # para JWT_SECRET
openssl rand -base64 32   # para BACKUP_PASS (guardarla fuera del servidor)
```

## 2. Base de datos Master / Replica

```bash
docker compose up -d                  # Master (3306) y Replica (3307)
./scripts/verificar-replicacion.sh    # tablas iguales, replicación y solo lectura
```

El Master carga al crearse `schema_v1.sql`, `data.sql`, `schema_tickets.sql` y
`data_tickets.sql`. La Replica queda con `super_read_only` y recibe los cambios por
replicación GTID. El backend envía las transacciones de solo lectura a la Replica.

## 3. Alta disponibilidad de la API

```bash
docker compose -f docker-compose.yml -f docker-compose.ha.yml up -d --build
./scripts/prueba-failover.sh
```

| Componente | Función |
|---|---|
| `api-node-1`, `api-node-2` | Dos instancias idénticas del backend |
| `balanceador` (Nginx) | Reparte en round robin, saca de la rotación al nodo con 2 fallos seguidos durante 10 s y reintenta en el nodo sano las peticiones idempotentes |

La API sigue en `http://localhost:8080`; la cabecera `X-Served-By` indica qué nodo
respondió. La prueba de failover detiene el nodo 1 con tráfico continuo y verifica
0 errores visibles, conmutación en 3 s o menos y la reincorporación del nodo.

**Límites:** el balanceador y el Master siguen siendo puntos únicos de falla; las
peticiones POST no se reintentan en el otro nodo para no duplicar operaciones.

## 4. Respaldos automáticos

```bash
docker compose -f docker-compose.yml -f docker-compose.backup.yml up -d --build respaldo
./scripts/prueba-respaldo-automatico.sh
```

Cada ciclo hace `mysqldump` consistente, calcula el SHA-256, cifra con AES-256 y sube
el respaldo a un bucket con Object Lock en modo COMPLIANCE (inmutable durante
`BACKUP_RETENCION_DIAS`). Luego lo descarga de nuevo para verificar el SHA-256.

| Variable | Uso | Por defecto |
|---|---|---|
| `BACKUP_INTERVALO_SEGUNDOS` | Periodo entre respaldos | 86400 (diario) |
| `BACKUP_HORA_UTC` | Hora fija diaria (HH:MM) | vacío |
| `BACKUP_RETENCION_DIAS` | Retención inmutable de cada respaldo | 1 |
| `BACKUP_PASS` | Clave de cifrado AES-256 | obligatoria |

El almacén `almacen-s3` (CloudServer) es solo para laboratorio. En producción se usa un
bucket real con Object Lock en otra región o proveedor.

## 5. Restaurar un respaldo

```bash
# 1. Descargar el objeto cifrado del bucket y descifrarlo
openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 -pass env:BACKUP_PASS \
  -in respaldo.sql.gz.enc -out respaldo.sql.gz
sha256sum respaldo.sql.gz > respaldo.sql.gz.sha256

# 2. Restaurar en un MySQL nuevo y verificar tablas, integridad y filas
./scripts/probar-restauracion.sh respaldo.sql.gz
# CONSERVAR=1 deja el servidor restaurado en marcha para apuntar el backend a él
```
