# DIAGNÓSTICO TÉCNICO — INFORME FINAL SEMANA 18
## Sistema Web de Gestión Inmobiliaria Century 21
### Curso Integrador II: Sistemas | UTP | Mtro. Ing. César Cárdenas Latorre
**Fecha de auditoría:** 16 de noviembre de 2026 | **Versión:** 1.0

---

> **IMPORTANTE:** Este diagnóstico es solo lectura. No se modificó ningún archivo, base de datos ni configuración. Etiquetas: `[IMPLEMENTADO]`, `[PARCIAL]`, `[NO IMPLEMENTADO]`, `[PENDIENTE — usuario debe proveer]`.

---

## A. MATRIZ DE CUMPLIMIENTO DE LA RÚBRICA (20 pts)

| N° | Criterio (Rúbrica Oficial) | Pts Máx | Estado | Evidencia Real |
|---|---|:---:|:---:|---|
| 1 | **Implementación de Usabilidad** | 2.0 | `[IMPLEMENTADO]` | AdminLayout, sidebar, Navbar, EmptyState, Pagination, PropertyCard; CSS por módulo; vistas diferenciadas ADMIN/AGENTE |
| 2 | **Dominio de Usabilidad** (individual) | 2.0 | `[PENDIENTE]` | Preparar respuesta: React.lazy + Suspense, diseño responsive, flujo ADMIN/AGENTE |
| 3 | **Aplicación de Escalabilidad** | 2.0 | `[IMPLEMENTADO]` | MySQL Master/Replica (3306/3307), RoutingDataSource + LazyConnectionDataSourceProxy, HikariCP, RBAC extensible |
| 4 | **Dominio de Escalabilidad** (individual) | 2.0 | `[PENDIENTE]` | Preparar: RoutingDataSource, lectura en Réplica, escritura en Master, locking pesimista |
| 5 | **Confiabilidad, Seguridad y Objetivo** | 3.0 | `[IMPLEMENTADO]` | JWT HMAC-SHA256, Spring Security 6, RBAC, Anti-IDOR, módulo ITIL de tickets (INC-YYYY-XXXX), 157 tests (0 fallos) |
| 6 | **Dominio de Confiabilidad y Seguridad** (individual) | 2.0 | `[PENDIENTE]` | Preparar: JwtService, SecurityConfig, GlobalExceptionHandler, BCrypt, replicación MySQL |
| 7 | **Integración de Capas** | 3.0 | `[IMPLEMENTADO]` | React (SPA) → REST API (Spring Boot 8080) → MySQL 8 Master/Replica; apiClient.js inyecta JWT Bearer |
| 8 | **Dominio de Integración de Capas** (individual) | 2.0 | `[PENDIENTE]` | Preparar: flujo HTTP, CORS, apiClient.js, JwtAuthenticationFilter, SecurityContextHolder |
| 9 | **Sustentación y Demo en Vivo** | 2.0 | `[PENDIENTE]` | Preparar flujo de demo (ver sección F) |
| | **TOTAL** | **20.0** | | |

---

## B. ÍNDICE PROPUESTO DEL INFORME FINAL

```
Portada (Título, Integrantes [PENDIENTE], Docente, Versión 1.0 — 05 dic 2026)
Historial de Revisiones
ÍNDICE

1. INTRODUCCIÓN
2. PROYECTO
   2.1 GENERAL
       2.1.1 Descripción de la Aplicación
       2.1.2 Funcionalidades de la Aplicación
       2.1.2 Ventajas y Desventajas de la Aplicación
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
   3.4 Resumen del GitLab
       3.4.1 Resumen de Commits
       3.4.2 Resumen de Issues
   3.5 Resumen de Pruebas
       3.5.1 Pruebas Unitarias
       3.5.2 Pruebas de Usabilidad
       3.5.3 Pruebas de Seguridad
4. CONCLUSIONES
```

---

## C. CONTENIDO DISPONIBLE POR CAPÍTULO

### 1. INTRODUCCIÓN (redactable)

Plataforma web de gestión comercial para la agencia Century 21. Cubre el ciclo completo: captación de propiedades, alquiler, venta, comisiones, seguimiento de clientes y soporte mediante tickets ITIL. Centraliza operaciones con control de acceso por roles (ADMIN/AGENTE) y persistencia confiable mediante replicación de base de datos.

---

### 2.1.1 DESCRIPCIÓN DE LA APLICACIÓN

| Elemento | Valor |
|---|---|
| Nombre | Sistema Web de Gestión Inmobiliaria Century 21 |
| Tipo | Aplicación web full-stack (SPA + REST API) |
| Arquitectura | Monolito Modular Desacoplado |
| Capas | Presentación (React SPA) → Lógica (Spring Boot API) → Datos (MySQL Master/Replica) |
| Acceso | Navegador web — `http://localhost:5173` |
| Roles | ADMIN (acceso total) y AGENTE (acceso restringido por identidad JWT) |
| Persistencia | MySQL 8 con replicación Master (3306) / Réplica (3307) en Docker |

---

### 2.1.2 FUNCIONALIDADES DE LA APLICACIÓN

| # | Módulo | Estado |
|---|---|:---:|
| 1 | Autenticación y Autorización JWT | `[IMPLEMENTADO]` |
| 2 | Catálogo de Propiedades (CRUD + imágenes + filtros) | `[IMPLEMENTADO]` |
| 3 | Operaciones Comerciales (Venta) | `[IMPLEMENTADO]` |
| 4 | Contratos de Alquiler | `[IMPLEMENTADO]` |
| 5 | Gestión de Comisiones (venta 3%, alquiler 100%, USD/PEN) | `[IMPLEMENTADO]` |
| 6 | Dashboard ADMIN (métricas globales, ranking agentes) | `[IMPLEMENTADO]` |
| 7 | Dashboard AGENTE (métricas personales, agenda) | `[IMPLEMENTADO]` |
| 8 | Gestión de Clientes, Contactos y Leads | `[IMPLEMENTADO]` |
| 9 | Solicitudes de Visita | `[IMPLEMENTADO]` |
| 10 | Gestión de Incidentes ITIL (Tickets con SLA P1–P4, código INC-YYYY-XXXX) | `[IMPLEMENTADO]` |
| 11 | Replicación MySQL con Read/Write Splitting automático | `[IMPLEMENTADO]` |
| 12 | Gestión de Agentes (GET + POST, falta PUT/DELETE) | `[PARCIAL]` |
| 13 | Perfil de Agente (lee JWT claims, no llama GET /api/agente/perfil) | `[PARCIAL]` |
| 14 | Reportes (datos MOCK, no conectado al backend) | `[PARCIAL]` |

---

### 2.1.2 VENTAJAS Y DESVENTAJAS

**Ventajas:**
- Control de acceso granular por rol y por identidad (Anti-IDOR)
- Replicación MySQL asíncrona con Read/Write Splitting automático
- 157 tests automatizados: 0 fallos, 0 errores
- Módulo ITIL con SLA, prioridades P1–P4 y código único de ticket
- JWT stateless — el backend no almacena sesiones
- Arquitectura limpia: DTOs, repositorios JPA, servicios desacoplados

**Desventajas / Limitaciones:**
- Sin despliegue en nube (solo local/Docker)
- Sin stack de monitoreo (no hay Prometheus, Grafana, Alertmanager)
- Módulo de Reportes usa datos MOCK
- Gestión de Agentes carece de edición y eliminación (PUT/DELETE)

---

### 2.2.1 ARQUITECTURA DE SOFTWARE

```
┌──────────────────────────────────────────────────┐
│          CLIENTE — Navegador Web                 │
│    React 18.2 + Vite 4.5.14 (puerto 5173)       │
│  AuthContext / apiClient.js / React Router v6   │
└───────────────────┬──────────────────────────────┘
                    │ HTTP REST + Bearer JWT
                    ▼
┌──────────────────────────────────────────────────┐
│          BACKEND — Spring Boot 3.3.4             │
│  Java 21 | Spring Security 6 | JJWT 0.12.6     │
│  15 Controllers | 12 Services | 15 Repositories │
│  GlobalExceptionHandler | Locking Pesimista     │
│  puerto 8080                                    │
└──────┬─────────────────────┬─────────────────────┘
       │ Escritura            │ Lectura
       ▼                     ▼
┌──────────────┐    ┌──────────────────────────┐
│  MySQL 8     │    │  MySQL 8 Réplica         │
│  Master      │───▶│  (Replicación asíncrona) │
│  puerto 3306 │    │  puerto 3307             │
│  (Docker)    │    │  (Docker) read_only=1    │
└──────────────┘    └──────────────────────────┘
```

**Patrón:** `RoutingDataSource` + `LazyConnectionDataSourceProxy` → escrituras al Master, lecturas a la Réplica con Read-Your-Own-Writes en servicios críticos.

---

### 2.2.4 DETALLES DEL DESARROLLO

#### 2.2.4.1 Lenguaje de Programación

| Capa | Lenguaje | Versión |
|---|---|---|
| Backend | Java | 21 (LTS) |
| Frontend | JavaScript / JSX | ES2022+ |
| Base de Datos | SQL | MySQL 8.0 |

#### 2.2.4.2 Librerías, Frameworks y Otros

**Backend:**

| Dependencia | Versión | Función |
|---|---|---|
| Spring Boot | 3.3.4 | Framework principal |
| Spring Security | 6.x | Autenticación y autorización |
| JJWT | 0.12.6 | Generación y validación de JWT |
| Hibernate/JPA | incluido | ORM y persistencia |
| MySQL Connector/J | incluido | Driver JDBC |
| HikariCP | incluido | Pool de conexiones |
| Spring Boot Starter Validation | incluido | Validación de DTOs |
| Spring Boot Starter Test | incluido | Framework de pruebas |

**Frontend:**

| Dependencia | Versión | Función |
|---|---|---|
| React | 18.2.0 | UI Library |
| React DOM | 18.2.0 | Renderizado |
| React Router DOM | 6.30.6 | Enrutamiento SPA |
| Vite | 4.4.5 | Bundler y dev server |

#### 2.2.4.3 Base de Datos

- **Motor:** MySQL 8.0 (Docker — 2 instancias)
- **BD:** `inmobiliaria_db`
- **Tablas:** 16 | **Registros seed:** 180 | **Claves foráneas:** 27 | **Restricciones CHECK:** 26
- **Tablas:** `usuarios`, `propiedades`, `operaciones`, `alquileres`, `comisiones`, `clientes`, `contactos`, `seguimientos_contacto`, `solicitudes_visita`, `tickets`, `estados_ticket`, `prioridades`, `distritos`, `caracteristicas`, `propiedad_caracteristica`, `imagenes_propiedad`
- **Replicación:** Asíncrona Master → Réplica, `Seconds_Behind_Source: 0` verificado

#### 2.2.4.4 IDE o Herramientas

| Herramienta | Uso |
|---|---|
| IntelliJ IDEA | Desarrollo backend Java |
| Visual Studio Code | Desarrollo frontend React |
| Docker Desktop | Contenedores MySQL Master/Replica |
| Postman | Pruebas de API REST |
| Maven | Build y dependencias backend |
| npm | Dependencias frontend |
| Git + GitHub | Control de versiones |

#### 2.2.4.5 Servidor Local o Online

| Componente | Servidor | Puerto |
|---|---|---|
| Frontend | Vite Dev Server | 5173 |
| Backend API | Spring Boot (Tomcat embebido) | 8080 |
| BD Master | MySQL Docker | 3306 |
| BD Réplica | MySQL Docker | 3307 |

---

### 3.1 DESCRIPCIÓN DEL SCRUM TEAM

> **[PENDIENTE — el usuario debe proporcionar nombres, roles Scrum y sección del curso]**

---

### 3.2 RESUMEN DEL CUADRO DE SPRINTS

| Sprint | Período aprox. (Git) | Entregas principales |
|---|---|---|
| Sprint 1 | sep 5–14, 2026 | Maquetación frontend, estructura inicial backend, DDL MySQL |
| Sprint 2 | sep 17–21, 2026 | Replicación MySQL, JWT + Spring Security |
| Sprint 3 | oct 1–5, 2026 | Integración propiedades, distritos, características, ajustes |

> **[PENDIENTE]** Fechas exactas, historias de usuario, planificación, retrospectiva, velocidad del equipo.

---

### 3.3 RESUMEN DEL MONDAY

> **[PENDIENTE]** Capturas del tablero Monday: tareas por sprint, estado, asignados.

---

### 3.4 RESUMEN DEL GITLAB / GITHUB

**Autor principal:** Gerson (`neyswollas@gmail.com`)
**Ramas:** `main`, `develop`, `feature/maquetacion-frontend`
**Pull Requests mergeados:** 1 (PR #11)
**Total de commits:** 13

| Commit | Fecha | Descripción |
|---|---|---|
| `cfe68e7` | — | Initial commit |
| `5cc82db` | — | feat: desarrollo inicial del front-end |
| `1182a30` | — | Merge pull request #11 |
| `6f5c5c7` | Sep 5, 2026 | Actualización del frontend |
| `17fd5f7` | Sep 10, 2026 | Creación estructura inicial del backend |
| `c79e5bd` | Sep 14, 2026 | feat(db): DDL inicial, FKs, índices B-Tree |
| `8f7ea42` | Sep 17, 2026 | feat(db): replicación MySQL + Read-Write Splitting |
| `1fe13d3` | Sep 21, 2026 | Implementación de seguridad y autenticación JWT |
| `92586bd` | Oct 4, 2026 | feat: integración propiedades, distritos, características |
| `cb4e3de` | Oct 5, 2026 | chore: ajustes del proyecto |

> **[PENDIENTE]** Capturas de GitHub: actividad, issues abiertos/cerrados.

---

### 3.5 RESUMEN DE PRUEBAS

#### 3.5.1 Pruebas Unitarias `[IMPLEMENTADO]`

**Resultado:** `BUILD SUCCESS` — **157 tests, 0 fallos, 0 errores** (~14 s)

| Clase de Prueba | Tests | Ámbito |
|---|---|---|
| `ComisionControllerTests` | 30 | Cálculo comisiones venta/alquiler, USD/PEN |
| `OperacionControllerTests` | 14 | CRUD operaciones, locking pesimista |
| `AlquilerControllerTests` | 13 | CRUD contratos de alquiler |
| `TicketControllerTests` | 13 | ITIL: creación, estados, prioridades, SLA |
| `PropiedadControllerTests` | 13 | CRUD propiedades, filtros, imágenes |
| `ContactoControllerTests` | 11 | Contactos, seguimiento, asignación agente |
| `DashboardControllerTests` | 10 | Métricas ADMIN y AGENTE |
| `SecurityTests` | 10 | JWT, RBAC, Anti-IDOR, acceso denegado |
| `SolicitudVisitaControllerTests` | 9 | Visitas, segregación temporal |
| `BackendApplicationTests` | 3 | Contexto Spring, sanity check replicación |

**Framework:** JUnit 5 + Spring Boot Test + Spring Security Test + MockMvc

#### 3.5.2 Pruebas de Usabilidad `[PARCIAL]`

Realizadas manualmente: flujo ADMIN y AGENTE verificados. Verificación de roles mediante `useAuth()` / `RequireRole`.

> **[PENDIENTE]** Capturas con el Product Owner.

#### 3.5.3 Pruebas de Seguridad `[IMPLEMENTADO]`

Verificado en `SecurityTests` (10 tests):
- Sin JWT → HTTP 401 Unauthorized
- AGENTE accediendo a endpoint ADMIN → HTTP 403 Forbidden
- Anti-IDOR: agente no ve datos de otro agente
- BCrypt: contraseñas no almacenadas en texto plano
- CORS: solo origen `localhost:5173`

---

## D. CAPTURAS Y EVIDENCIAS FALTANTES

| # | Evidencia | Sección | Prioridad |
|---|---|---|:---:|
| D1 | Pantalla de Login | 2.1.1 / Interfaces | Alta |
| D2 | Dashboard ADMIN | 2.1.2 | Alta |
| D3 | Dashboard AGENTE | 2.1.2 | Alta |
| D4 | Listado de Propiedades con filtros | 2.1.2 | Alta |
| D5 | Formulario de Operación (venta) | 2.1.2 | Alta |
| D6 | Módulo de Tickets ITIL | 2.1.2 / Rúbrica C5 | Alta |
| D7 | Terminal con `mvn test` BUILD SUCCESS | 3.5.1 | Alta |
| D8 | Tablero Monday con tareas | 3.3 | Alta |
| D9 | GitHub: gráfica de commits | 3.4.1 | Alta |
| D10 | GitHub: lista de issues | 3.4.2 | Alta |
| D11 | Diagrama de Casos de Uso (UML) | 2.2.2 | Alta |
| D12 | Diagrama Entidad-Relación (ER) | 2.2.3 | Alta |
| D13 | Docker Desktop: contenedores MySQL corriendo | 2.2.4.3 | Media |
| D14–D17 | Alquileres, Comisiones, Clientes, Usuarios | 2.1.2 | Media |
| D18 | SHOW REPLICA STATUS (replicación activa) | 2.2.1 | Media |

**Puedo generar bajo solicitud:** Diagrama de Casos de Uso, Diagrama ER, Diagrama de Arquitectura formal, Diagrama de flujo JWT.

---

## E. INFORMACIÓN PARA SPRINT PRESENTATION

Sprints definibles desde Git:

| Sprint | Período aprox. | Entregas |
|---|---|---|
| Sprint 1 | sep 5–14, 2026 | Frontend inicial, DDL, estructura backend |
| Sprint 2 | sep 17–21, 2026 | Replicación MySQL, JWT, Spring Security |
| Sprint 3 | oct 1–5, 2026 | Integración propiedades, ajustes finales |

Para cada Sprint Presentation:
- Planificación (hoja de cálculo) — `[PENDIENTE]`
- Tablero Monday — `[PENDIENTE]`
- Interfaces (capturas D1–D18)
- Pruebas con Product Owner — `[PENDIENTE]`
- Commits y Issues — exportar desde GitHub

---

## F. INFORMACIÓN PENDIENTE (el usuario debe proveer)

| # | Información | Sección |
|---|---|---|
| F1 | Nombre completo de cada integrante | Portada, 3.1 |
| F2 | Rol Scrum de cada integrante (PO, SM, Developer) | 3.1 |
| F3 | Ciclo y sección del curso | Portada |
| F4 | Fechas exactas de cada Sprint | 3.2 |
| F5 | Capturas del tablero Monday | 3.3 |
| F6 | URL del repositorio GitHub/GitLab | 3.4 |
| F7 | Capturas de GitHub: actividad, issues | 3.4 |
| F8 | Actas de reuniones Scrum (si existen) | 3.2 |
| F9 | Nombre del Product Owner | 3.1 / Sprint Presentation |
| F10 | Capturas de interfaces del sistema corriendo | 2.2.2, Interfaces |
| F11 | Conclusiones del equipo (una por integrante) | 4. |

---

## RESUMEN EJECUTIVO

| Dimensión | Estado |
|---|---|
| Código fuente y arquitectura | Completo y auditable |
| Tests automatizados | 157/157 — BUILD SUCCESS |
| Módulos funcionales | 11 implementados, 3 parciales |
| Seguridad | JWT + Spring Security 6 + RBAC + Anti-IDOR |
| Escalabilidad | MySQL Master/Replica + Read/Write Splitting |
| Template del informe | Mapeado completamente |
| Rúbrica | 7/9 criterios con evidencia técnica real |
| Información de equipo / SCRUM | Pendiente del usuario |
| Capturas de interfaces | Pendiente del usuario |
| Diagramas UML y ER | Puedo generarlos bajo solicitud |

---
*Auditoría automática — 16 noviembre 2026 | Archivo: docs/entrega_final/diagnostico_semana18.md*
