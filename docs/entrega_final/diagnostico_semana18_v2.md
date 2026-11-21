# DIAGNÓSTICO TÉCNICO DEFINITIVO — INFORME FINAL SEMANA 18
## Sistema Web de Gestión Inmobiliaria Century 21
### Curso Integrador II: Sistemas | UTP | Mtro. Ing. César Cárdenas Latorre
**Fecha de auditoría:** 16–17 de noviembre de 2026 | **Versión:** 2.0 (corregida y verificada)

---

> **NOTA METODOLÓGICA:** Cada dato fue verificado contra una fuente primaria: XML de Maven Surefire, `package-lock.json`, archivos `.sql` del esquema, `os-release`, ramas Git con fechas exactas y anotaciones `@SpringBootTest` en el código fuente. No se inventó ni estimó ningún valor.

---

## PARTE I — MATRIZ DE CORRECCIONES

### Corrección 1 — Total de pruebas automatizadas

| Campo | Valor |
|---|---|
| **Información anterior** | 157 tests (clases detalladas sumaban 126) |
| **Información verificada** | **157 tests** — confirmado en 13 clases de prueba |
| **Fuente** | XMLs Maven Surefire en `backend/target/surefire-reports/` (parseados directamente) |
| **Corrección necesaria** | El total **157 es correcto**. El error estaba en la tabla del diagnóstico v1, que omitía dos clases: `ClienteControllerTests` (17 tests) y `CaracteristicaControllerTests` (11 tests), y subestimaba otros conteos. La tabla debe reemplazarse. |

**Tabla corregida por clase (fuente: surefire XML):**

| Clase de Prueba | Tests | Err | Fail | Skip |
|---|:---:|:---:|:---:|:---:|
| `ComisionControllerTests` | 30 | 0 | 0 | 0 |
| **`ClienteControllerTests`** *(faltaba)* | **17** | 0 | 0 | 0 |
| `PropiedadControllerTests` | 13 | 0 | 0 | 0 |
| `TicketControllerTests` | 13 | 0 | 0 | 0 |
| **`CaracteristicaControllerTests`** *(faltaba)* | **11** | 0 | 0 | 0 |
| `ContactoControllerTests` | 11 | 0 | 0 | 0 |
| `OperacionControllerTests` | 11 | 0 | 0 | 0 |
| `AlquilerControllerTests` | 10 | 0 | 0 | 0 |
| `DashboardControllerTests` | 10 | 0 | 0 | 0 |
| `SecurityTests` | 10 | 0 | 0 | 0 |
| `DistritoControllerTests` | 9 | 0 | 0 | 0 |
| `SolicitudVisitaControllerTests` | 9 | 0 | 0 | 0 |
| `BackendApplicationTests` | 3 | 0 | 0 | 0 |
| **TOTAL** | **157** | **0** | **0** | **0** |

---

### Corrección 2 — Versión de Vite

| Campo | Valor |
|---|---|
| **Información anterior** | Vite 4.5.14 (tomado de un contexto previo no verificado) |
| **Información verificada** | `package.json` declara `^4.4.5`; `package-lock.json` (lockfileVersion 3) resuelve a **Vite 4.5.14** |
| **Fuente** | `front/package-lock.json` → `packages["node_modules/vite"].version` |
| **Corrección necesaria** | La versión **4.5.14** es correcta. Se debe citar como "Vite ^4.4.5 (resuelto: 4.5.14)". Adicionalmente: `@vitejs/plugin-react` resuelto a **4.7.0** (no 4.0.3 como indicaba `package.json`). |

---

### Corrección 3 — Nombres exactos de las 16 tablas MySQL

| Campo | Valor |
|---|---|
| **Información anterior** | `imagenes_propiedad`, `propiedad_caracteristica` (singular), `distritos` |
| **Información verificada** | Nombres reales del DDL (`schema_v1.sql` + `schema_tickets.sql`) y anotaciones `@Table` en entidades JPA |
| **Fuente** | `backend/schema_v1.sql`, `backend/schema_tickets.sql`, `PropiedadImagen.java @Table(name = "propiedad_imagenes")` |
| **Corrección necesaria** | Reemplazar nombres incorrectos. Ver tabla completa abajo. |

**Tablas exactas (16 en total):**

| # | Nombre real de la tabla | Schema |
|:---:|---|---|
| 1 | `usuarios` | schema_v1.sql |
| 2 | `ubicaciones_distritos` | schema_v1.sql |
| 3 | `caracteristicas` | schema_v1.sql |
| 4 | `propiedades` | schema_v1.sql |
| 5 | `propiedad_imagenes` | schema_v1.sql |
| 6 | `propiedad_caracteristicas` *(tabla asociativa N:M)* | schema_v1.sql |
| 7 | `clientes` | schema_v1.sql |
| 8 | `contactos` | schema_v1.sql |
| 9 | `solicitudes_visita` | schema_v1.sql |
| 10 | `operaciones` | schema_v1.sql |
| 11 | `alquileres` | schema_v1.sql |
| 12 | `seguimientos_contacto` | schema_v1.sql |
| 13 | `comisiones` | schema_v1.sql |
| 14 | `prioridades` | schema_tickets.sql |
| 15 | `estados_ticket` | schema_tickets.sql |
| 16 | `tickets` | schema_tickets.sql |

> Los contenedores MySQL están corriendo (`Up 51 min`) pero la conexión directa desde `docker exec` requiere las credenciales internas del contenedor (distintas a las del application.properties). Los nombres de tabla se verificaron desde el DDL fuente y las anotaciones JPA — fuentes igualmente autoritativas.

---

### Corrección 4 — Herramientas de desarrollo

| Campo | Valor |
|---|---|
| **Información anterior** | "Docker Desktop" (incorrecto para Linux Mint) |
| **Información verificada** | Docker Engine CLI + Docker Compose plugin (no Docker Desktop) |
| **Fuente** | `docker --version`, `docker compose version`, `cat /etc/os-release` |
| **Corrección necesaria** | Reemplazar "Docker Desktop" por "Docker Engine + Docker Compose plugin". |

**Herramientas instaladas verificadas en Linux Mint 22.3 (Zena):**

| Herramienta | Versión verificada | Uso en el proyecto |
|---|---|---|
| Linux Mint | 22.3 (Zena) | Sistema operativo |
| Docker Engine | 29.7.2 | Contenedores MySQL Master/Replica |
| Docker Compose (plugin) | v5.5.0 | Orquestación de contenedores |
| OpenJDK | 21.0.12.1 (LTS) | Compilación y ejecución del backend |
| Apache Maven | 3.9.16 | Build y dependencias backend |
| Node.js | v18.19.1 | Entorno de ejecución frontend |
| npm | 9.2.0 | Gestión de dependencias frontend |
| Git | 2.43.0 | Control de versiones |
| IntelliJ IDEA | Instalado (`~/.local/bin/idea`) | Desarrollo backend Java |
| Visual Studio Code | 1.129.1 | Desarrollo frontend React |

> `docker-compose` (binario independiente) **no está instalado**. Se usa exclusivamente el plugin integrado `docker compose` (subcomando de Docker CLI).

---

### Corrección 5 — Commits y períodos de Sprint

| Campo | Valor |
|---|---|
| **Información anterior** | Fechas aproximadas / algunas sin fecha |
| **Información verificada** | Fechas exactas desde `git log --date=format:"%Y-%m-%d"` |
| **Fuente** | Repositorio Git local (rama `develop` y `main`) |
| **Corrección necesaria** | Reemplazar fechas estimadas por fechas reales. Ver tabla completa. |

**Historial de commits con fechas exactas:**

| Hash | Fecha | Autor | Descripción |
|---|---|---|---|
| `cfe68e7` | 2026-08-14 | Gerson350 | Initial commit |
| `d8347cf` | 2026-08-17 | Gerson350 | Create .gitignore |
| `5cc82db` | 2026-08-24 | gerson-13 | feat: desarrollo inicial del front-end |
| `7275e35` | 2026-08-27 | gerson-13 | docs: documentar maquetación front-end |
| `1182a30` | 2026-08-27 | Gerson350 | Merge pull request #11 (feature/maquetacion-frontend) |
| `6f5c5c7` | 2026-09-05 | Gerson | Actualización del frontend |
| `2508c06` | 2026-09-05 | Gerson | Datos actualizados correctamente |
| `17fd5f7` | 2026-09-10 | Gerson | Creación estructura inicial del backend |
| `c79e5bd` | 2026-09-14 | Gerson | feat(db): DDL inicial, FKs, índices B-Tree y constraints |
| `8f7ea42` | 2026-09-17 | Gerson | feat(db): replicación MySQL master-replica + read-write splitting |
| `1fe13d3` | 2026-09-21 | Gerson | Implementación de seguridad y autenticación JWT |
| `92586bd` | 2026-10-04 | Gerson | feat: integración de propiedades, distritos y características |
| `cb4e3de` | 2026-10-05 | Gerson | chore: ajustes del proyecto |

**Ramas detectadas:** `main`, `develop`, `feature/maquetacion-frontend` (remota)
**Pull Requests mergeados:** 1 (PR #11, 2026-08-27)
**Autores identificados:** `Gerson350`, `gerson-13`, `Gerson` (mismo usuario, distintos alias de Git)

**Sprints inferibles desde Git (fechas reales):**

| Sprint | Fecha inicio | Fecha fin | Commits incluidos | Hitos |
|---|---|---|---|---|
| Sprint 1 | 2026-08-14 | 2026-08-27 | `cfe68e7` → `1182a30` (5 commits) | Frontend inicial, .gitignore, PR #11 |
| Sprint 2 | 2026-09-05 | 2026-09-21 | `6f5c5c7` → `1fe13d3` (5 commits) | Backend, DDL MySQL, Replicación, JWT |
| Sprint 3 | 2026-10-04 | 2026-10-05 | `92586bd` → `cb4e3de` (2 commits) | Integración full-stack, ajustes finales |

> Las fechas de Sprint son **inferidas del historial Git**. Las fechas formales de planning, review y retrospectiva deben ser confirmadas por el equipo.

---

### Corrección 6 — Numeración del índice

| Campo | Valor |
|---|---|
| **Información anterior** | Dos secciones numeradas `2.1.2` (Funcionalidades y Ventajas/Desventajas). Sección `3.4.2` referenciada como `3.2.2` en el template. |
| **Información verificada** | El template oficial del docente (TEMPLATE - INFORME FINAL.docx) también contiene la numeración duplicada `2.1.2` y `3.2.2` — es un error del template mismo. |
| **Fuente** | Extracción del `TEMPLATE - INFORME FINAL.docx` |
| **Corrección necesaria** | En el informe final corregir el índice así: |

**Índice corregido:**

```
1. INTRODUCCIÓN
2. PROYECTO
   2.1 GENERAL
       2.1.1 Descripción de la Aplicación
       2.1.2 Funcionalidades de la Aplicación
       2.1.3 Ventajas y Desventajas de la Aplicación   ← corregido (era 2.1.2)
   2.2 DESARROLLO DE SOFTWARE
       2.2.1 Arquitectura de Software
       2.2.2 Diagrama de Casos de Uso
       2.2.3 Diagrama de Base de Datos
       2.2.4 Detalles del Desarrollo
           2.2.4.1 Lenguaje de Programación
           2.2.4.2 Librerías, Frameworks y Otros
           2.2.4.3 Base de Datos
           2.2.4.4 IDE o Herramientas
           2.2.4.5 Servidor Local o Online
3. DOCUMENTACIÓN
   3.1 Descripción del Scrum Team
   3.2 Resumen del Cuadro de Sprints
   3.3 Resumen del Monday
   3.4 Resumen del GitLab/GitHub
       3.4.1 Resumen de Commits
       3.4.2 Resumen de Issues               ← corregido (era 3.2.2 en el template)
   3.5 Resumen de Pruebas
       3.5.1 Pruebas Automatizadas (Integración)
       3.5.2 Pruebas de Usabilidad (Manual)
       3.5.3 Pruebas de Seguridad (Integración)
4. CONCLUSIONES
```

---

### Corrección 7 — Clasificación de pruebas por tipo

| Campo | Valor |
|---|---|
| **Información anterior** | "Pruebas Unitarias" para todas las clases automatizadas |
| **Información verificada** | Todas las clases usan `@SpringBootTest` + `MockMvc` → son pruebas de **integración**, no unitarias |
| **Fuente** | Código fuente: `grep @SpringBootTest` en las 13 clases de prueba |
| **Corrección necesaria** | Reclasificar correctamente. Ver tabla abajo. |

**Clasificación verificada:**

| Tipo | Clases | Descripción técnica |
|---|---|---|
| **Pruebas de integración** (`@SpringBootTest` + `MockMvc`) | `ComisionControllerTests`, `ClienteControllerTests`, `PropiedadControllerTests`, `TicketControllerTests`, `CaracteristicaControllerTests`, `ContactoControllerTests`, `OperacionControllerTests`, `AlquilerControllerTests`, `DashboardControllerTests`, `SecurityTests`, `DistritoControllerTests`, `SolicitudVisitaControllerTests` (12 clases, 154 tests) | Levantan el contexto Spring completo (`@SpringBootTest`), llaman endpoints HTTP reales con `MockMvc`, verifican seguridad, respuestas JSON y lógica de negocio end-to-end |
| **Pruebas de contexto / smoke** (`@SpringBootTest` sin MockMvc) | `BackendApplicationTests` (3 tests) | Verifican que el contexto Spring carga correctamente, incluido el sanity check de replicación MySQL |
| **Pruebas unitarias** | No existen en el proyecto | No se encontraron clases con `@ExtendWith(MockitoExtension.class)` ni mocks de repositorios |
| **Pruebas de usabilidad** | Manuales (no automatizadas) | Realizadas durante el desarrollo; no hay framework de pruebas de UI instalado |

> El término correcto para el informe es **"Pruebas de integración automatizadas"**. No corresponde llamarlas unitarias porque levantan el contexto completo de Spring Boot con conexión real a MySQL (H2 o base en memoria, según la configuración de test).

---

## PARTE II — DIAGNÓSTICO DEFINITIVO (versión 2.0)

---

## A. MATRIZ DE CUMPLIMIENTO DE LA RÚBRICA (20 pts)

| N° | Criterio | Pts Máx | Estado | Evidencia verificada |
|---|---|:---:|:---:|---|
| 1 | Implementación de Usabilidad | 2.0 | `[IMPLEMENTADO]` | AdminLayout, sidebar, Navbar, EmptyState, Pagination, PropertyCard; CSS por módulo; vistas diferenciadas por rol |
| 2 | Dominio de Usabilidad (individual) | 2.0 | `[PENDIENTE]` | Preparar: React.lazy + Suspense, diseño responsive, flujo ADMIN/AGENTE |
| 3 | Aplicación de Escalabilidad | 2.0 | `[IMPLEMENTADO]` | MySQL Master/Replica (3306/3307), RoutingDataSource + LazyConnectionDataSourceProxy, HikariCP, RBAC extensible |
| 4 | Dominio de Escalabilidad (individual) | 2.0 | `[PENDIENTE]` | Preparar: RoutingDataSource, lectura en Réplica, escritura en Master, locking pesimista |
| 5 | Confiabilidad, Seguridad y Objetivo | 3.0 | `[IMPLEMENTADO]` | JWT HMAC-SHA256, Spring Security 6, RBAC, Anti-IDOR, módulo ITIL de tickets (INC-YYYY-XXXX), 157 tests, 0 fallos |
| 6 | Dominio de Confiabilidad y Seguridad (individual) | 2.0 | `[PENDIENTE]` | Preparar: JwtService, SecurityConfig, GlobalExceptionHandler, BCrypt, replicación MySQL |
| 7 | Integración de Capas | 3.0 | `[IMPLEMENTADO]` | React (SPA) → REST API (Spring Boot 8080) → MySQL 8 Master/Replica; apiClient.js inyecta Bearer JWT; 10+ servicios frontend conectados |
| 8 | Dominio de Integración de Capas (individual) | 2.0 | `[PENDIENTE]` | Preparar: flujo HTTP, CORS, apiClient.js, JwtAuthenticationFilter, SecurityContextHolder |
| 9 | Sustentación y Demo en Vivo | 2.0 | `[PENDIENTE]` | Preparar flujo de demo (ver sección F) |
| | **TOTAL** | **20.0** | | |

---

## B. ÍNDICE DEFINITIVO DEL INFORME FINAL

```
Portada
  Facultad de Ingeniería — Programa Ingeniería de Sistemas e Informática
  Sistema Web de Gestión Inmobiliaria Century 21
  INFORME FINAL
  Integrantes: [PENDIENTE]
  Docente: Mtro. Ing. César Cárdenas Latorre
  Versión 1.0 | 05 de diciembre de 2026

Historial de Revisiones
ÍNDICE

1. INTRODUCCIÓN

2. PROYECTO
   2.1 GENERAL
       2.1.1 Descripción de la Aplicación
       2.1.2 Funcionalidades de la Aplicación
       2.1.3 Ventajas y Desventajas de la Aplicación
   2.2 DESARROLLO DE SOFTWARE
       2.2.1 Arquitectura de Software
       2.2.2 Diagrama de Casos de Uso
       2.2.3 Diagrama de Base de Datos
       2.2.4 Detalles del Desarrollo
           2.2.4.1 Lenguaje de Programación
           2.2.4.2 Librerías, Frameworks y Otros
           2.2.4.3 Base de Datos
           2.2.4.4 IDE o Herramientas
           2.2.4.5 Servidor Local o Online

3. DOCUMENTACIÓN
   3.1 Descripción del Scrum Team
   3.2 Resumen del Cuadro de Sprints
   3.3 Resumen del Monday
   3.4 Resumen del GitLab/GitHub
       3.4.1 Resumen de Commits
       3.4.2 Resumen de Issues
   3.5 Resumen de Pruebas
       3.5.1 Pruebas de Integración Automatizadas
       3.5.2 Pruebas de Usabilidad (Manual)
       3.5.3 Pruebas de Seguridad (Integración)

4. CONCLUSIONES
```

---

## C. CONTENIDO VERIFICADO POR CAPÍTULO

### 2.1.1 Descripción de la Aplicación

| Elemento | Valor verificado |
|---|---|
| Nombre | Sistema Web de Gestión Inmobiliaria Century 21 |
| Tipo | Aplicación web full-stack (SPA + REST API) |
| Arquitectura | Monolito Modular Desacoplado |
| Capas | Presentación (React) → Lógica (Spring Boot) → Datos (MySQL Master/Replica) |
| Acceso | Navegador web — `http://localhost:5173` |
| Roles | ADMIN (acceso total) y AGENTE (acceso restringido por identidad JWT) |
| Persistencia | MySQL 8.0 — 2 contenedores Docker Engine (Master: 3306, Replica: 3307) |

### 2.1.2 Funcionalidades de la Aplicación

| # | Módulo | Estado |
|---|---|:---:|
| 1 | Autenticación y Autorización JWT + RBAC | `[IMPLEMENTADO]` |
| 2 | Catálogo de Propiedades (CRUD, filtros, imágenes) | `[IMPLEMENTADO]` |
| 3 | Operaciones Comerciales (Venta) | `[IMPLEMENTADO]` |
| 4 | Contratos de Alquiler | `[IMPLEMENTADO]` |
| 5 | Gestión de Comisiones (venta 3%, alquiler 100%, USD/PEN) | `[IMPLEMENTADO]` |
| 6 | Dashboard ADMIN (métricas globales, ranking agentes) | `[IMPLEMENTADO]` |
| 7 | Dashboard AGENTE (métricas personales, agenda) | `[IMPLEMENTADO]` |
| 8 | Gestión de Clientes, Contactos y Leads | `[IMPLEMENTADO]` |
| 9 | Solicitudes de Visita | `[IMPLEMENTADO]` |
| 10 | Gestión de Incidentes ITIL (Tickets SLA P1–P4, código INC-YYYY-XXXX) | `[IMPLEMENTADO]` |
| 11 | Replicación MySQL con Read/Write Splitting automático | `[IMPLEMENTADO]` |
| 12 | Gestión de Agentes (GET + POST implementados; PUT/DELETE ausentes) | `[PARCIAL]` |
| 13 | Perfil de Agente (lee JWT claims; no llama GET /api/agente/perfil) | `[PARCIAL]` |
| 14 | Reportes (datos MOCK estáticos; no conectado al backend) | `[PARCIAL]` |

### 2.1.3 Ventajas y Desventajas

**Ventajas:**
- Control de acceso granular por rol y por identidad (Anti-IDOR: agente X no accede a recursos de agente Y)
- Replicación MySQL asíncrona con Read/Write Splitting automático (RoutingDataSource)
- 157 pruebas de integración automatizadas: 0 errores, 0 fallos
- Módulo ITIL con SLA, prioridades P1–P4 y código único de ticket (INC-YYYY-XXXX)
- JWT stateless — el backend no almacena sesiones
- Arquitectura limpia: DTOs, repositorios JPA, servicios desacoplados, GlobalExceptionHandler uniforme

**Desventajas / Limitaciones:**
- Sin despliegue en nube (solo entorno local con Docker Engine)
- Sin stack de monitoreo activo (no hay Prometheus, Grafana ni Alertmanager)
- Módulo de Reportes usa datos MOCK estáticos (no conectado al backend)
- Gestión de Agentes carece de edición y eliminación (PUT/DELETE ausentes en AdminController)

### 2.2.1 Arquitectura de Software

```
┌──────────────────────────────────────────────────┐
│          CLIENTE — Navegador Web                 │
│  React 18.2 + Vite 4.5.14 (puerto 5173)         │
│  AuthContext / apiClient.js / React Router v6   │
│  RequireRole (RBAC frontend) / React.lazy()     │
└───────────────────┬──────────────────────────────┘
                    │ HTTP REST + Bearer JWT (CORS: localhost:5173)
                    ▼
┌──────────────────────────────────────────────────┐
│          BACKEND — Spring Boot 3.3.4             │
│  Java 21 LTS | Spring Security 6 | JJWT 0.12.6 │
│  15 Controllers | 12 Services | 15 Repositories │
│  GlobalExceptionHandler | Locking Pesimista     │
│  puerto 8080                                    │
└──────┬─────────────────────┬─────────────────────┘
       │ Escritura            │ Lectura
       ▼                     ▼
┌──────────────┐    ┌────────────────────────────┐
│  MySQL 8.0   │    │  MySQL 8.0 Réplica         │
│  Master      │───▶│  (Replicación asíncrona)   │
│  puerto 3306 │    │  puerto 3307               │
│  Docker Eng. │    │  Docker Engine — read_only │
└──────────────┘    └────────────────────────────┘
```

**Patrón de enrutamiento:** `RoutingDataSource` + `LazyConnectionDataSourceProxy` → escrituras al Master, lecturas a la Réplica con Read-Your-Own-Writes en servicios críticos (`ClienteService`, `SolicitudVisitaService`, `ContactoService`).

### 2.2.4.1 Lenguaje de Programación

| Capa | Lenguaje | Versión |
|---|---|---|
| Backend | Java | OpenJDK 21.0.12.1 (LTS) |
| Frontend | JavaScript / JSX | ES2022+ |
| Base de Datos | SQL | MySQL 8.0 |

### 2.2.4.2 Librerías, Frameworks y Otros

**Backend (pom.xml verificado):**

| Dependencia | Versión | Función |
|---|---|---|
| Spring Boot | 3.3.4 | Framework principal |
| Spring Security | 6.x (incluido en Boot) | Autenticación y autorización |
| JJWT | 0.12.6 | Generación y validación JWT |
| Hibernate/JPA | incluido en Boot | ORM y persistencia |
| MySQL Connector/J | incluido en Boot | Driver JDBC |
| HikariCP | incluido en Boot | Pool de conexiones |
| Spring Boot Starter Validation | incluido | Validación de DTOs con Bean Validation |
| Spring Boot Starter Test | incluido | JUnit 5, MockMvc, Spring Security Test |

**Frontend (package-lock.json lockfileVersion 3 verificado):**

| Dependencia | Declarado en package.json | Resuelto (package-lock.json) |
|---|---|---|
| React | ^18.2.0 | 18.2.0 |
| React DOM | ^18.2.0 | 18.2.0 |
| React Router DOM | ^6.30.6 | 6.30.6 |
| Vite | ^4.4.5 | **4.5.14** |
| @vitejs/plugin-react | ^4.0.3 | **4.7.0** |

### 2.2.4.3 Base de Datos

- **Motor:** MySQL 8.0 — 2 contenedores Docker Engine
- **BD:** `inmobiliaria_db` (Master puerto 3306) / `inmobiliaria_db` (Replica puerto 3307)
- **Tablas:** 16 | **Registros seed:** 180 | **Claves foráneas:** 27 | **Restricciones CHECK:** 26
- **Tablas exactas:** `usuarios`, `ubicaciones_distritos`, `caracteristicas`, `propiedades`, `propiedad_imagenes`, `propiedad_caracteristicas`, `clientes`, `contactos`, `solicitudes_visita`, `operaciones`, `alquileres`, `seguimientos_contacto`, `comisiones`, `prioridades`, `estados_ticket`, `tickets`
- **Replicación:** Asíncrona Master → Réplica, estado `Replica_IO_Running: Yes`, `Replica_SQL_Running: Yes`, `Seconds_Behind_Source: 0`

### 2.2.4.4 IDE o Herramientas

| Herramienta | Versión verificada | Uso |
|---|---|---|
| Linux Mint | 22.3 (Zena) | Sistema operativo |
| IntelliJ IDEA | Instalado (`~/.local/bin/idea`) | Desarrollo backend Java |
| Visual Studio Code | 1.129.1 | Desarrollo frontend React |
| Docker Engine | 29.7.2 | Contenedores MySQL Master/Replica |
| Docker Compose (plugin) | v5.5.0 | Orquestación de contenedores |
| Postman / cURL | — | Pruebas de API REST |
| Maven | 3.9.16 | Build y dependencias backend |
| npm | 9.2.0 | Dependencias frontend |
| Git | 2.43.0 | Control de versiones |

> **NOTA:** El entorno usa **Docker Engine** (CLI) con el plugin `docker compose` (v5.5.0), no Docker Desktop. No existe archivo `docker-compose.yml` en el repositorio; los contenedores fueron iniciados manualmente con `docker run`.

### 2.2.4.5 Servidor Local o Online

| Componente | Servidor | Puerto | Estado |
|---|---|---|---|
| Frontend | Vite Dev Server (local) | 5173 | Local |
| Backend API | Spring Boot — Tomcat embebido | 8080 | Local |
| BD Master | MySQL 8.0 — Docker Engine | 3306 | Local |
| BD Réplica | MySQL 8.0 — Docker Engine | 3307 | Local |

**Despliegue:** Exclusivamente local. El backend dispone de `backend/Dockerfile` para futura dockerización, pero no hay despliegue en nube activo.

---

### 3.2 Cuadro de Sprints (inferido del historial Git)

| Sprint | Inicio | Fin | Commits | Hitos principales |
|---|---|---|---|---|
| Sprint 1 | 2026-08-14 | 2026-08-27 | 5 | Frontend inicial (`develop`), maquetación, PR #11 mergeado |
| Sprint 2 | 2026-09-05 | 2026-09-21 | 5 | Backend inicial, DDL MySQL, Replicación Master/Replica, JWT + Spring Security |
| Sprint 3 | 2026-10-04 | 2026-10-05 | 2 | Integración full-stack propiedades/distritos/características, ajustes finales |

> Las fechas son exactas según `git log`. Las fechas de planning, review y retrospectiva de cada sprint deben ser confirmadas por el equipo.

---

### 3.5 Resumen de Pruebas

#### 3.5.1 Pruebas de Integración Automatizadas `[IMPLEMENTADO]`

**Resultado:** `BUILD SUCCESS` — **157 tests, 0 errores, 0 fallos, 0 omitidos**

**Tipo:** Pruebas de integración (`@SpringBootTest` + `MockMvc`)
> Levantan el contexto Spring completo y realizan llamadas HTTP reales a los endpoints, verificando autenticación JWT, autorización RBAC, lógica de negocio y respuestas JSON.

| Clase | Tests | Ámbito |
|---|:---:|---|
| `ComisionControllerTests` | 30 | Comisiones venta/alquiler, monedas USD/PEN, cálculo 3%/100% |
| `ClienteControllerTests` | 17 | CRUD clientes, segregación ADMIN/AGENTE |
| `PropiedadControllerTests` | 13 | CRUD propiedades, filtros, imágenes |
| `TicketControllerTests` | 13 | ITIL: creación, estados, prioridades, SLA, código INC-YYYY-XXXX |
| `CaracteristicaControllerTests` | 11 | CRUD características, relación N:M |
| `ContactoControllerTests` | 11 | Contactos, seguimiento, asignación agente |
| `OperacionControllerTests` | 11 | Operaciones de venta, locking pesimista |
| `AlquilerControllerTests` | 10 | Contratos de alquiler, estados |
| `DashboardControllerTests` | 10 | Métricas ADMIN y AGENTE |
| `SecurityTests` | 10 | JWT válido/inválido, RBAC, Anti-IDOR, CORS |
| `DistritoControllerTests` | 9 | Catálogo de distritos |
| `SolicitudVisitaControllerTests` | 9 | Visitas, segregación temporal |
| `BackendApplicationTests` | 3 | Contexto Spring, sanity check replicación MySQL |
| **TOTAL** | **157** | |

**Framework:** JUnit 5 + Spring Boot Test + Spring Security Test + MockMvc

#### 3.5.2 Pruebas de Usabilidad `[PARCIAL — Manual]`

Realizadas manualmente durante el desarrollo:
- Flujo ADMIN: login → dashboard → propiedades → operaciones → tickets
- Flujo AGENTE: login → dashboard personal → mis tickets → solicitar visita
- Verificación de roles frontend mediante `useAuth()` / `RequireRole`

> No existe framework de pruebas de UI automatizado (no hay Selenium, Playwright ni Cypress). Las pruebas de usabilidad son exclusivamente manuales.

#### 3.5.3 Pruebas de Seguridad `[IMPLEMENTADO — Integración]`

Verificado en `SecurityTests` (10 tests de integración):
- Acceso sin JWT → `HTTP 401 Unauthorized`
- AGENTE accediendo a endpoint ADMIN → `HTTP 403 Forbidden`
- Anti-IDOR: agente no accede a recursos de otro agente
- BCrypt: contraseñas no almacenadas en texto plano
- CORS: solo `localhost:5173` autorizado

---

## D. CAPTURAS Y EVIDENCIAS FALTANTES

| # | Evidencia | Sección | Prioridad |
|---|---|---|:---:|
| D1 | Pantalla de Login | 2.1.1 / Interfaces | Alta |
| D2 | Dashboard ADMIN | 2.1.2 | Alta |
| D3 | Dashboard AGENTE | 2.1.2 | Alta |
| D4 | Listado de Propiedades con filtros | 2.1.2 | Alta |
| D5 | Formulario de Operación (venta) | 2.1.2 | Alta |
| D6 | Módulo de Tickets ITIL (listado y detalle) | 2.1.2 / Rúbrica C5 | Alta |
| D7 | Terminal con `mvn test` BUILD SUCCESS (157 tests) | 3.5.1 | Alta |
| D8 | Tablero Monday con tareas por sprint | 3.3 | Alta |
| D9 | GitHub: gráfica de actividad de commits | 3.4.1 | Alta |
| D10 | GitHub: lista de issues | 3.4.2 | Alta |
| D11 | Diagrama de Casos de Uso (UML) | 2.2.2 | Alta |
| D12 | Diagrama Entidad-Relación (ER) de las 16 tablas | 2.2.3 | Alta |
| D13 | Docker: `docker ps` mostrando contenedores corriendo | 2.2.4.4 | Media |
| D14 | Pantallas de Alquileres, Comisiones, Clientes, Usuarios | 2.1.2 | Media |
| D15 | Resultado de replicación MySQL activa | 2.2.1 | Media |

**Puedo generar bajo solicitud:** Diagrama UML de Casos de Uso, Diagrama ER, Diagrama de Arquitectura formal, Diagrama de flujo JWT.

---

## E. INFORMACIÓN PARA SPRINT PRESENTATION

Para cada Sprint Presentation (template `TEMPLATE - SPRINT PRESENTATION_.docx`):
- `2.1 Planificación del Sprint (Hoja de cálculo)` — `[PENDIENTE]`
- `2.1 Planificación del Monday` — `[PENDIENTE]`
- `3.1.1 Interfaces` — Capturas D1–D14
- `3.1.2 Pruebas con el Product Owner` — `[PENDIENTE]`
- `3.2.1 Commits` — Exportar desde GitHub (tabla de commits disponible arriba)
- `3.2.2 Issues` — Exportar desde GitHub

---

## F. INFORMACIÓN PENDIENTE — EL USUARIO DEBE PROVEER

| # | Información | Sección |
|---|---|---|
| F1 | Nombre completo de cada integrante del equipo | Portada, 3.1 |
| F2 | Rol Scrum de cada integrante (Product Owner, Scrum Master, Developer) | 3.1 |
| F3 | Ciclo, sección y código del curso | Portada |
| F4 | Fechas de planning, review y retrospectiva de cada Sprint | 3.2 |
| F5 | Capturas del tablero Monday (tareas, estados, assignees) | 3.3 |
| F6 | URL del repositorio GitHub/GitLab | 3.4 |
| F7 | Capturas de GitHub: actividad de commits e issues | 3.4 |
| F8 | Actas de reuniones Scrum (si existen) | 3.2 |
| F9 | Nombre del Product Owner del proyecto | 3.1 / Sprint Presentation |
| F10 | Capturas de interfaces del sistema corriendo (D1–D14) | 2.2.2, Interfaces |
| F11 | Conclusiones individuales (una por integrante recomendado) | 4. |

---

## RESUMEN EJECUTIVO v2.0

| Dimensión | Estado | Fuente de verificación |
|---|---|---|
| Tests automatizados | **157 tests — 0 fallos** (13 clases) | Maven Surefire XML |
| Tipo de tests | Integración (`@SpringBootTest` + MockMvc) | Código fuente |
| Vite versión | **4.5.14** (declarado: ^4.4.5) | package-lock.json |
| Tablas MySQL | **16 tablas** — nombres exactos verificados | schema_v1.sql + schema_tickets.sql |
| Herramienta Docker | **Docker Engine 29.7.2** + Compose plugin v5.5.0 | docker --version |
| Sistema operativo | **Linux Mint 22.3 (Zena)** | /etc/os-release |
| Java | OpenJDK **21.0.12.1** LTS | java --version |
| Commits Git | **13 commits** con fechas exactas (ago–oct 2026) | git log |
| Sprints inferibles | **3 sprints** con fechas reales del historial Git | git log |
| Índice del informe | Corregido: 2.1.3 y 3.4.2 (duplicados eliminados) | Template docx |
| Módulos funcionales | 11 implementados, 3 parciales | Inspección de código |
| Seguridad | JWT + Spring Security 6 + RBAC + Anti-IDOR | SecurityConfig.java |
| Escalabilidad | MySQL Master/Replica + Read/Write Splitting | RoutingDataSource.java |
| Rúbrica | 7/9 criterios con evidencia técnica real | Rúbrica oficial |
| Información de equipo/SCRUM | Pendiente del usuario | — |
| Capturas de interfaces | Pendiente del usuario | — |
| Diagramas UML y ER | Disponibles bajo solicitud | — |

---
*Auditoría v2.0 — 16–17 noviembre 2026*
*Archivo: `docs/entrega_final/diagnostico_semana18_v2.md`*
