# Despliegue en Render con MySQL gestionado (Aiven)

Despliega la API (Docker) y el frontend (sitio estático) en Render con el plan
gratuito, y la base de datos en un MySQL gratuito de Aiven. Todo se define en
`render.yaml` (Blueprint).

## 1. Base de datos en Aiven

1. Crear una cuenta en https://aiven.io y un servicio **MySQL** con el plan **Free**.
2. Cuando el servicio esté *Running*, copiar de *Connection information*:
   **Host**, **Port**, **User** (`avnadmin`) y **Password**.
3. Cargar el esquema y los datos desde la PC (requiere Docker):

```bash
export REMOTO_HOST=<host> REMOTO_PUERTO=<port> REMOTO_USUARIO=avnadmin REMOTO_CLAVE='<password>'
./scripts/cargar-bd-remota.sh
```

Debe terminar con `LISTO` y listar 16 tablas.

## 2. Servicios en Render

1. Render > **New** > **Blueprint** > repositorio y rama con `render.yaml`.
2. Completar las variables que pide:

| Servicio | Variable | Valor |
|---|---|---|
| inmobiliaria-api-va | `DB_HOST`, `DB_HOST_REPLICA` | Host de Aiven (el mismo en las dos) |
| inmobiliaria-api-va | `DB_PORT_MASTER`, `DB_PORT_REPLICA` | Puerto de Aiven (el mismo en las dos) |
| inmobiliaria-api-va | `DB_USER`, `DB_PASSWORD` | Usuario y contraseña de Aiven |
| inmobiliaria-api-va | `CORS_ALLOWED_ORIGINS` | URL real del sitio, por ejemplo `https://inmobiliaria-web-xxxx.onrender.com` |
| inmobiliaria-web | `VITE_API_URL` | URL real de la API, por ejemplo `https://inmobiliaria-api-va-xxxx.onrender.com` |

`JWT_SECRET` se genera solo. Si Render asigna otros nombres a los servicios,
usar las URL reales que muestra el panel.

3. Esperar a que la API quede *Live* (la primera compilación tarda unos minutos) y
   comprobar `https://<api>.onrender.com/actuator/health` → `{"status":"UP"}`.
   Render vigila `/actuator/health/liveness`, que no depende de la base de datos.

## Notas

- **Región:** la API debe estar en la misma región que la base. Con el plan Developer,
  Aiven asigna la región dentro del continente (en este despliegue, DigitalOcean `nyc`);
  por eso la API va en Render **Virginia**. Con la API en Oregon, cada consulta cruzaba
  EE. UU. y el catálogo tardaba ~2.7 s solo en idas y vueltas a la base.

- En este despliegue Master y Replica apuntan al mismo servidor: la separación
  real de lecturas y escrituras se demuestra con `docker-compose.yml`.
- El plan gratuito de Render suspende el servicio tras 15 minutos sin tráfico; la
  primera petición después tarda en responder. Antes de una demostración, abrir
  `/actuator/health` y esperar a que responda.
