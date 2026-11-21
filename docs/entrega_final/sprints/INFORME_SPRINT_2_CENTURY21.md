# FACULTAD DE INGENIERÍA
## PROGRAMA INGENIERÍA DE SISTEMAS E INFORMÁTICA

# SISTEMA WEB DE GESTIÓN INMOBILIARIA CENTURY 21
## INFORME DEL SPRINT 2

**Curso:** Curso Integrador II: Sistemas  
**Docente:** Mtro. Ing. César Cárdenas Latorre  
**Período del Sprint:** 05/09/2026 – 21/09/2026  

**Integrantes:**
- Gerson (`neyswollas@gmail.com`) — Scrum Master / Tech Lead Full-Stack
- `[PENDIENTE: Nombre y Apellidos del Integrante 2]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 3]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 4]`

**Versión:** 1.0  |  **Fecha:** 21 de septiembre del 2026

---

## HISTORIAL DE REVISIONES

| Fecha | Versión | Descripción | Autor |
| :--- | :---: | :--- | :--- |
| 05/09/2026 | 0.1 | Actualización de rutas Frontend y configuración Vite. | Equipo Scrum / Gerson |
| 17/09/2026 | 0.5 | DDL MySQL 8.0, Replicación Master-Replica y Read/Write Splitting. | Equipo Scrum / Gerson |
| 21/09/2026 | 1.0 | Seguridad Spring Security 6 + JWT HMAC-SHA256 y SecurityTests. | Equipo Scrum / Gerson |

---

## 1. INTRODUCCIÓN

El presente informe documenta los avances del Sprint 2 del Sistema Web de Gestión Inmobiliaria Century 21, ejecutado entre el 05 y el 21 de septiembre del 2026. Esta iteración marcó la transición desde una maquetación estática hacia una arquitectura empresarial de tres capas conectada a base de datos real.
El Sprint Goal se centró en cuatro pilares técnicos críticos: (1) actualizar la configuración del Frontend y la carga de rutas; (2) inicializar el Backend en Spring Boot 3.3.4 con OpenJDK 21 LTS; (3) diseñar el esquema relacional DDL en MySQL 8.0 junto con la arquitectura de alta disponibilidad Master-Replica (puertos 3306 y 3307) y enrutamiento Read/Write Splitting; y (4) implementar la seguridad stateless mediante Spring Security 6, tokens JWT (JJWT 0.12.6), cifrado BCrypt y pruebas automatizadas de seguridad.

## 2. DOCUMENTACIÓN

### 2.1 PLANIFICACIÓN DEL SPRINT (HOJA DE CÁLCULO)

| ID | Historia de Usuario / Tarea Técnica | Responsable | Módulo / Archivos Clave | Estado |
| :--- | :--- | :--- | :--- | :--- |
| HU-07 | Actualización del Frontend, rutas y configuración de Vite. | Developer Frontend | front/index.html, App.jsx, Home.jsx, vite.config.js | Completado |
| HU-08 | Inicialización de proyecto Backend Spring Boot 3.3.4 + Maven + OpenJDK 21. | Tech Lead Backend | backend/pom.xml, BackendApplication.java | Completado |
| HU-09 | Estructuración DDL relacional inicial con FKs, índices B-Tree y CHECK. | Developer BD / Backend | backend/schema_v1.sql (13 tablas, 365 líneas) | Completado |
| HU-10 | Replicación MySQL Master (:3306) / Réplica (:3307) y Read/Write Splitting. | Tech Lead / Infra | DataSourceConfig, RoutingDataSource, ReplicationSanityCheckService | Completado |
| HU-11 | Autenticación stateless JWT (HMAC-SHA256), BCrypt, RBAC y Anti-IDOR base. | Tech Lead Seguridad | SecurityConfig, JwtService, JwtAuthenticationFilter, AuthController | Completado |
| HU-12 | Conexión real Login y Gestión de Usuarios desde React al Backend + SecurityTests. | Full-Stack / QA | apiClient.js, AuthContext.jsx, Usuarios.jsx, SecurityTests.java | Completado |

> `[PENDIENTE — Insertar captura de Hoja de Cálculo (Sprint Backlog, Story Points y Burndown del Sprint 2)]`

### 2.2 PLANIFICACIÓN DEL MONDAY

En Monday.com se dio seguimiento al avance de las historias de infraestructura de base de datos (DDL y Docker Master/Replica), construcción del API de autenticación y pruebas de seguridad, completando todos los ítems comprometidos al 21/09/2026.

> `[PENDIENTE — Insertar captura del tablero Monday.com correspondiente al Sprint 2]`

## 3. DESARROLLO

### 3.1 FUNCIONAMIENTO

En el Sprint 2 se consolidó el núcleo arquitectónico y de seguridad del sistema sobre Spring Boot 3.3.4 y MySQL 8.0 en contenedores Docker Engine:
• Base de Datos y Escalabilidad (commits c79e5bd y 8f7ea42): Se definió schema_v1.sql con 13 tablas de negocio inmobiliario, claves foráneas, índices B-Tree y restricciones CHECK. Se desplegaron dos contenedores MySQL 8.0 (Master puerto 3306 con server_id=1 y read_only=0; Réplica puerto 3307 con server_id=2, read_only=1 y super_read_only=1). En Java, DataSourceConfig envuelve a RoutingDataSource con LazyConnectionDataSourceProxy para dirigir automáticamente consultas @Transactional(readOnly=true) hacia la Réplica y escrituras hacia el Master, validado al arranque por ReplicationSanityCheckService.
• Seguridad JWT, RBAC y Conexión Frontend (commit 1fe13d3): Se implementó SecurityConfig (stateless, CORS localhost:5173), JwtService (firma HMAC-SHA256, expiración 24h), JwtAuthenticationFilter, GlobalExceptionHandler, DataSeeder (usuarios semilla con BCrypt), AuthController (/api/auth/login), AdminController (/api/admin/agentes) y AgenteController (/api/agente/perfil). En React se creó apiClient.js para inyectar automáticamente el header Authorization: Bearer y manejar respuestas 401, conectando Login.jsx, AuthContext.jsx (clave 'sesion_actual') y Usuarios.jsx.

![Figura 1 (Sprint 2). Arquitectura de Software, JWT y Enrutamiento Read/Write Splitting.](../diagramas/03_arquitectura_software.png)

#### 3.1.1 INTERFACES

Interfaces funcionales conectadas al Backend durante el Sprint 2: Pantalla de Login autenticado contra /api/auth/login (JWT) y módulo de Administración de Usuarios/Agentes (Usuarios.jsx conectado a /api/admin/agentes con encriptación BCrypt), además de la evidencia en consola del Sanity Check de replicación MySQL.

> `[PENDIENTE — Insertar capturas del Login JWT funcionando, Creación de Agente en Usuarios.jsx y estado de Docker/Replicación MySQL]`

#### 3.1.2 PRUEBAS CON EL PRODUCT OWNER

| ID | Escenario Evaluado | Criterio / Evidencia Real | Estado |
| :---: | :--- | :--- | :---: |
| PO-S2-01 | Autenticación con credenciales reales en Login.jsx y almacenamiento seguro en 'sesion_actual'. | Generación de token JWT válido y redirección por rol (ADMIN / AGENTE). | Aprobado |
| PO-S2-02 | Creación de nuevo agente desde Usuarios.jsx como ADMIN y validación de password BCrypt. | Usuario guardado en MySQL Master con hash $2a$10$... sin exponer contraseña en JSON. | Aprobado |
| PO-S2-03 | Verificación de control RBAC en SecurityTests.java (acceso sin token y acceso cruzado). | Rechazo HTTP 401/403 ante peticiones no autorizadas o tokens manipulados. | Aprobado |
| PO-S2-04 | Sanity Check de replicación MySQL Master (:3306) -> Réplica (:3307) al iniciar Backend. | Hilos IO y SQL activos y desfase Seconds_Behind_Source = 0. | Aprobado |

> `[PENDIENTE — Insertar captura de ejecución de SecurityTests / BackendApplicationTests y aprobación del Product Owner]`

### 3.2 GITLAB / GITHUB

#### 3.2.1 COMMITS

Commits verificados en el historial Git del Sprint 2 (05/09/2026 al 21/09/2026):

| N° | Hash | Fecha | Autor | Rama | Detalle y Alcance Real |
| :-: | :---: | :---: | :--- | :--- | :--- |
| 1 | 6f5c5c7 | 2026-09-05 | Gerson | develop | Actualizacion del frontend (7 archivos, +136 / -82 líneas). |
| 2 | 2508c06 | 2026-09-05 | Gerson | develop | Datos actualizados correctamente (7 archivos, +19 / -25 líneas). |
| 3 | 17fd5f7 | 2026-09-10 | Gerson | develop | Creacion estructura inicial del backend (backend/.gitkeep). |
| 4 | c79e5bd | 2026-09-14 | Gerson | develop | feat(db): estructuracion DDL inicial con FKs, indices B-Tree y constraints (6 archivos, +540 líneas). |
| 5 | 8f7ea42 | 2026-09-17 | Gerson | develop | feat(db): implementacion de replicacion mysql master-replica y read-write splitting en spring boot (10 archivos, +360 / -33). |
| 6 | 1fe13d3 | 2026-09-21 | Gerson | develop | Implementacion de seguridad y autenticacion JWT (27 archivos, +1,652 / -130). |

> `[PENDIENTE — Insertar captura de la lista de commits del Sprint 2 en GitHub/GitLab]`

#### 3.2.2 ISSUES

Incidencias técnicas y mitigaciones resueltas en el Sprint 2: (1) Diferimiento de conexión JDBC: Hibernate solicitaba conexión física antes de que Spring propagara el atributo readOnly; se resolvió envolviendo RoutingDataSource con LazyConnectionDataSourceProxy en DataSourceConfig.java; (2) Validación de duplicidad de correo al registrar agentes mediante EmailAlreadyExistsException manejada en GlobalExceptionHandler; y (3) Protección de integridad en Réplica mediante super_read_only=1.

> `[PENDIENTE — Insertar captura de Issues y Pull Requests del Sprint 2 en GitHub/GitLab]`

## 4. CONCLUSIONES

- **1. Escalabilidad Implementada desde el Núcleo: **La arquitectura Master-Replica en Docker Engine junto con RoutingDataSource y LazyConnectionDataSourceProxy permite escalar las consultas de lectura sin modificar la lógica de negocio.
- **2. Seguridad Stateless Robusta: **Spring Security 6 + JWT (HMAC-SHA256) + BCrypt quedaron integrados de extremo a extremo entre React (apiClient.js) y Spring Boot, respaldados por SecurityTests.java.
- **3. Esquema Relacional Sólido: **El DDL schema_v1.sql garantizó la integridad referencial y reglas CHECK desde la base de datos antes de construir los módulos comerciales.
