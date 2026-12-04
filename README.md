# sistema-gestion-inmobiliaria
Sistema web para la gestión comercial, alquileres y control de comisiones de una inmobiliaria

## Estructura

| Carpeta | Contenido |
|---|---|
| `backend/` | API REST en Java 21 con Spring Boot 3.3 (Maven) y scripts SQL |
| `front/` | Frontend en React 18 con Vite |
| `monitoring/` | Prometheus, Alertmanager y Grafana |
| `db/`, `nginx/`, `scripts/` | Infraestructura Docker: replicación, balanceador, respaldos y pruebas |
| `pruebas/k6/` | Pruebas de rendimiento |
| `docs/` | Guías de operación |

## Documentación de la API

Con el backend en marcha: `http://localhost:8080/swagger-ui.html`.

## Entorno con Docker

```bash
cp .env.example .env          # completar las contraseñas
docker compose up -d          # MySQL Master + Replica
docker compose --profile app up -d --build   # además el backend en :8080
```

Alta disponibilidad (2 nodos + Nginx) y respaldos automáticos:
ver [docs/alta-disponibilidad-y-respaldos.md](docs/alta-disponibilidad-y-respaldos.md).

## Pruebas

- Backend: `mvn -f backend/pom.xml verify` (requiere MySQL Master y Replica).
- Rendimiento: ver [pruebas/k6/README.md](pruebas/k6/README.md).
- La integración continua ejecuta todo en cada Pull Request.
