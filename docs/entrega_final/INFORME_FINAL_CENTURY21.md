# FACULTAD DE INGENIERÍA
## PROGRAMA INGENIERÍA DE SISTEMAS E INFORMÁTICA

# SISTEMA WEB DE GESTIÓN INMOBILIARIA CENTURY 21
## INFORME FINAL

**Curso:** Curso Integrador II: Sistemas  
**Docente:** Mtro. Ing. César Cárdenas Latorre  

**Integrantes:**
- Gerson (`neyswollas@gmail.com`) — Líder Técnico / Desarrollador Full-Stack
- `[PENDIENTE: Nombre y Apellidos del Integrante 2]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 3]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 4]`

**Versión:** 1.0  
**Fecha:** 05 de diciembre del 2026  

---

## HISTORIAL DE REVISIONES

| Fecha | Versión | Descripción | Autor |
| :--- | :---: | :--- | :--- |
| 14/08/2026 | 0.1 | Creación del repositorio e inicio de maquetación Frontend (Sprint 1). | Equipo Scrum / Gerson |
| 21/09/2026 | 0.5 | Implementación de Backend Spring Boot, DDL MySQL 8.0, Replicación Master-Replica y Seguridad JWT (Sprint 2). | Equipo Scrum / Gerson |
| 05/10/2026 | 0.8 | Integración Full-Stack de módulos comerciales, alquileres, comisiones, CRM y módulo de incidentes ITIL (Sprint 3). | Equipo Scrum / Gerson |
| 18/11/2026 | 1.0 | Auditoría integral E2E, validación de 157 pruebas de integración y elaboración del Informe Final definitivo para la Semana 18. | Equipo Scrum / Gerson |

---

## ÍNDICE

1. [1. INTRODUCCIÓN](#1-introducción)
2. [2. PROYECTO](#2-proyecto)
   - [2.1 GENERAL](#21-general)
     - [2.1.1 DESCRIPCIÓN DE LA APLICACIÓN](#211-descripción-de-la-aplicación)
     - [2.1.2 FUNCIONALIDADES DE LA APLICACIÓN](#212-funcionalidades-de-la-aplicación)
     - [2.1.3 VENTAJAS Y DESVENTAJAS DE LA APLICACIÓN](#213-ventajas-y-desventajas-de-la-aplicación)
   - [2.2 DESARROLLO DE SOFTWARE](#22-desarrollo-de-software)
     - [2.2.1 ARQUITECTURA DE SOFTWARE](#221-arquitectura-de-software)
     - [2.2.2 DIAGRAMA DE CASOS DE USOS](#222-diagrama-de-casos-de-usos)
     - [2.2.3 DIAGRAMA DE BASE DE DATOS](#223-diagrama-de-base-de-datos)
     - [2.2.4 DETALLES DEL DESARROLLO](#224-detalles-del-desarrollo)
       - [2.2.4.1 LENGUAJE DE PROGRAMACIÓN](#2241-lenguaje-de-programación)
       - [2.2.4.2 LIBRERÍAS, FRAMEWORKS Y OTROS](#2242-librerías-frameworks-y-otros)
       - [2.2.4.3 BASE DE DATOS](#2243-base-de-datos)
       - [2.2.4.4 IDE O HERRAMIENTAS](#2244-ide-o-herramientas)
       - [2.2.4.5 SERVIDOR LOCAL O ONLINE](#2245-servidor-local-o-online)
3. [3. DOCUMENTACIÓN](#3-documentación)
   - [3.1 DESCRIPCIÓN SCRUM TEAM](#31-descripción-scrum-team)
   - [3.2 RESUMEN DEL CUADRO DE SPRINTS](#32-resumen-del-cuadro-de-sprints)
   - [3.3 RESUMEN DEL MONDAY](#33-resumen-del-monday)
   - [3.4 RESUMEN DEL GITLAB / GITHUB](#34-resumen-del-gitlab--github)
     - [3.4.1 RESUMEN COMMITS](#341-resumen-commits)
     - [3.4.2 RESUMEN ISSUES](#342-resumen-issues)
   - [3.5 RESUMEN DE PRUEBAS](#35-resumen-de-pruebas)
     - [3.5.1 PRUEBAS UNITARIAS Y DE INTEGRACIÓN AUTOMATIZADAS](#351-pruebas-unitarias-y-de-integración-automatizadas)
     - [3.5.2 PRUEBAS DE USABILIDAD](#352-pruebas-de-usabilidad)
     - [3.5.3 PRUEBAS DE SEGURIDAD](#353-pruebas-de-seguridad)
4. [4. CONCLUSIONES](#4-conclusiones)

---

## 1. INTRODUCCIÓN

El sector inmobiliario en Lima Metropolitana experimenta un crecimiento sostenido que demanda procesos comerciales ágiles, trazabilidad financiera rigurosa y atención oportuna a clientes compradores, vendedores e inquilinos. En las agencias afiliadas a la red **Century 21**, la gestión tradicional basada en hojas de cálculo aisladas y registros manuales ocasiona duplicidad de información, riesgo de cierres concurrentes sobre un mismo inmueble, demoras en el cálculo de comisiones de los asesores y carencia de un control formal sobre el soporte técnico interno.

El presente **Informe Final** documenta el diseño, construcción, integración y validación del **Sistema Web de Gestión Inmobiliaria Century 21**, desarrollado en el marco del **Curso Integrador II: Sistemas** de la Universidad Tecnológica del Perú (UTP). La solución consiste en una aplicación web Full-Stack de tres capas basada en una arquitectura de **Monolito Modular Desacoplado**, compuesta por una interfaz Single Page Application (SPA) en **React 18.2 + Vite 4.5.14**, una capa de servicios RESTful en **Spring Boot 3.3.4 con Java 21 LTS**, y una capa de persistencia relacional en **MySQL 8.0** desplegada en contenedores Docker bajo una topología de alta disponibilidad **Master-Replica** con separación dinámica de lecturas y escrituras (*Read/Write Splitting*).

El proyecto responde de forma integral a las cuatro unidades académicas y criterios de evaluación del curso:
1. **Usabilidad y Factores Humanos:** Interfaz web consistente y responsiva que segrega vistas administrativas (`ADMIN`) y operativas (`AGENTE`), incorporando carga diferida (*Code Splitting*), componentes reutilizables de retroalimentación visual y navegación intuitiva.
2. **Escalabilidad y Concurrencia:** Desacoplamiento entre cliente y servidor mediante API REST stateless, balanceo de carga de base de datos redirigiendo transacciones de lectura (`@Transactional(readOnly = true)`) hacia el nodo Réplica (puerto 3307) y transacciones de escritura hacia el nodo Master (puerto 3306) mediante `RoutingDataSource` y `LazyConnectionDataSourceProxy`, además de control de concurrencia con bloqueo pesimista (`PESSIMISTIC_WRITE`) en operaciones críticas.
3. **Confiabilidad, Seguridad y Gestión de Incidentes (ITIL):** Autenticación mediante **JSON Web Tokens (JWT)** firmados con algoritmo `HMAC-SHA256`, contraseñas cifradas con **BCrypt**, control de acceso basado en roles (**RBAC**), protección **Anti-IDOR** que vincula cada consulta a la identidad del token en `SecurityContextHolder`, e implementación completa de un módulo de **Gestión de Incidentes y Registro de Tickets alineado a ITIL** con códigos autogenerados (`INC-YYYY-XXXX`), estados de ciclo de vida y Acuerdos de Nivel de Servicio (**SLA** por prioridades P1 a P4).
4. **Integración Funcional de Capas y Calidad de Software:** Comunicación verificada de extremo a extremo entre el Frontend, el Backend y el clúster MySQL, respaldada por una batería de **157 pruebas de integración automatizadas** ejecutadas con JUnit 5 y MockMvc con un 100% de éxito (`0 errores, 0 fallos`).

---

## 2. PROYECTO

### 2.1 GENERAL

#### 2.1.1 DESCRIPCIÓN DE LA APLICACIÓN

El **Sistema Web de Gestión Inmobiliaria Century 21** es una plataforma empresarial web diseñada para centralizar y automatizar el ciclo de vida comercial e interno de una oficina inmobiliaria. La aplicación opera tanto como portal público de exhibición y captación de prospectos (leads y solicitudes de visita) como sistema interno de gestión (Backoffice) para administradores y asesores inmobiliarios.

| Atributo Técnico | Especificación Real del Sistema |
| :--- | :--- |
| **Nombre del Sistema** | Sistema Web de Gestión Inmobiliaria Century 21 |
| **Tipo de Aplicación** | Aplicación Web Full-Stack (SPA + API RESTful) |
| **Patrón Arquitectónico** | Monolito Modular Desacoplado en 3 Capas (Presentación, Lógica de Negocio, Datos) |
| **Capa de Presentación** | React 18.2.0 + Vite 4.5.14 (`http://localhost:5173`) |
| **Capa de Backend** | Spring Boot 3.3.4 + OpenJDK 21.0.12.1 LTS (`http://localhost:8080`) |
| **Seguridad y Sesiones** | Spring Security 6 + JWT (`JJWT 0.12.6`, HMAC-SHA256, 24h) + BCrypt |
| **Roles del Sistema** | `ADMIN` (Administrador General) y `AGENTE` (Asesor Inmobiliario) |
| **Capa de Persistencia** | Clúster MySQL 8.0 en Docker Engine: Master (`:3306` RW) y Réplica (`:3307` RO) |
| **Mecanismo de Escalabilidad BD** | `RoutingDataSource` + `LazyConnectionDataSourceProxy` (*Read/Write Splitting*) |
| **Cobertura de Pruebas** | 157 pruebas automatizadas de integración (`@SpringBootTest` + `MockMvc`), 0 fallos |

El sistema distingue tres perfiles de interacción:
- **Visitante Público:** Explora el catálogo de propiedades disponibles con filtros dinámicos, visualiza el detalle e imágenes de cada inmueble, envía consultas de contacto y agenda solicitudes de visita presencial sin necesidad de iniciar sesión.
- **Asesor Inmobiliario (`AGENTE`):** Accede a su Dashboard personal de rendimiento, administra las propiedades asignadas, gestiona su cartera exclusiva de clientes y prospectos bajo controles Anti-IDOR, registra el seguimiento de llamadas/notas sobre contactos, atiende solicitudes de visita, registra cierres de venta o contratos de alquiler, consulta sus comisiones devengadas y reporta tickets de soporte técnico.
- **Administrador (`ADMIN`):** Supervisa el Dashboard gerencial con indicadores globales y el ranking de productividad de asesores, da de alta nuevos agentes inmobiliarios, administra el catálogo total de inmuebles, distritos y amenidades, asigna leads entrantes a los asesores, aprueba o liquida el pago de comisiones (3% en ventas, 100% de una renta mensual en alquileres) y gobierna la mesa de ayuda ITIL asignando y resolviendo tickets de incidencia.

`[PENDIENTE — Insertar captura D1: Pantalla de Login y Portal Público del Sistema]`

---

#### 2.1.2 FUNCIONALIDADES DE LA APLICACIÓN

A partir de la auditoría técnica del código fuente, se detallan los módulos del sistema indicando su estado real de implementación (`[IMPLEMENTADO]` o `[PARCIAL]`), los roles autorizados y los componentes involucrados:

| N° | Módulo Funcional | Estado | Rol Autorizado | Descripción Técnica y Reglas de Negocio |
| :-: | :--- | :---: | :---: | :--- |
| **1** | **Autenticación JWT y Control RBAC** | `[IMPLEMENTADO]` | Público / Ambos | Validación de credenciales contra hashes BCrypt en MySQL (`POST /api/auth/login`), emisión de token JWT en clave `sesion_actual` (`AuthContext.jsx`) y protección de rutas mediante `RequireRole` en Frontend y `@PreAuthorize` en Backend. |
| **2** | **Catálogo de Propiedades y Galería** | `[IMPLEMENTADO]` | Público / Ambos | CRUD completo de inmuebles (`PropiedadController`), filtros multicriterio por distrito, operación (`Venta`/`Alquiler`), tipo y moneda (`USD`/`PEN`), gestión de galería de imágenes (`propiedad_imagenes`) y designación de imagen principal. |
| **3** | **Catálogos de Distritos y Características** | `[IMPLEMENTADO]` | `ADMIN` / Ambos | Gestión normalizada de distritos de Lima (`UbicacionDistritoController`) y catálogo de características/amenidades (`CaracteristicaController`) vinculadas en relación N:M (`propiedad_caracteristicas`). |
| **4** | **Operaciones Comerciales (Venta)** | `[IMPLEMENTADO]` | `ADMIN` / `AGENTE` | Registro de cierres de compraventa (`OperacionController`). Aplica bloqueo pesimista `PESSIMISTIC_WRITE` (`findByIdWithLock`) sobre el inmueble, actualiza su estado a `Vendida` y genera automáticamente la comisión del 3%. |
| **5** | **Contratos de Alquiler** | `[IMPLEMENTADO]` | `ADMIN` / `AGENTE` | Gestión del ciclo de vida de arrendamientos (`AlquilerController`): vigencia (`fecha_inicio`, `fecha_fin`), renta mensual, depósito de garantía, transición del inmueble a `Alquilada` y generación de comisión equivalente a 1 mes de renta (100%). |
| **6** | **Gestión y Liquidación de Comisiones** | `[IMPLEMENTADO]` | `ADMIN` / `AGENTE` | Cálculo automático y manual de comisiones (`ComisionController`) en `USD` y `PEN`, resumen financiero consolidado (`/api/comisiones/resumen`), liquidación de pago (`PATCH /{id}/pagar`) y anulación (`PATCH /{id}/cancelar`). |
| **7** | **Dashboard Gerencial (`ADMIN`)** | `[IMPLEMENTADO]` | `ADMIN` | Consolidación de KPIs globales (`GET /api/dashboard/admin`): inventario por estado, ingresos acumulados por moneda, comisiones pendientes/pagadas y ranking de asesores con mayor volumen de cierre. |
| **8** | **Dashboard Operativo (`AGENTE`)** | `[IMPLEMENTADO]` | `AGENTE` | Panel personalizado (`GET /api/dashboard/agente`) que extrae el email desde `SecurityContextHolder` para mostrar únicamente las propiedades, visitas programadas, leads y comisiones del asesor en sesión. |
| **9** | **Gestión de Clientes (CRM)** | `[IMPLEMENTADO]` | `ADMIN` / `AGENTE` | Directorio de compradores, vendedores, inquilinos y propietarios (`ClienteController`). Aplica aislamiento Anti-IDOR y patrón *Read-Your-Own-Writes* para evitar latencia de replicación tras la creación. |
| **10** | **Contactos, Leads y Seguimientos** | `[IMPLEMENTADO]` | Público / Ambos | Captación pública (`POST /api/public/contactos`), asignación de asesor por el `ADMIN` (`PUT /api/contactos/{id}/asignar`), cambio de estado y bitácora histórica de notas de seguimiento (`seguimientos_contacto`). |
| **11** | **Solicitudes de Visita** | `[IMPLEMENTADO]` | Público / Ambos | Agenda de visitas (`SolicitudVisitaController`) con validación de disponibilidad, franjas horarias (`Mañana`/`Tarde`) y estados (`Pendiente`, `Confirmada`, `Realizada`, `Cancelada`). |
| **12** | **Gestión de Incidentes y Tickets (ITIL)** | `[IMPLEMENTADO]` | `ADMIN` / `AGENTE` | Mesa de ayuda interna (`TicketController`, `Incidentes.jsx`). Generación de código único secuencial `INC-YYYY-XXXX`, catálogo de prioridades `P1` a `P4` con SLA (`2h`, `8h`, `24h`, `72h`), 5 estados ITIL y permisos diferenciados por rol vía `useAuth()`. |
| **13** | **Replicación MySQL y Read/Write Splitting** | `[IMPLEMENTADO]` | Sistema | Enrutamiento transparente de transacciones mediante `RoutingDataSource` y `LazyConnectionDataSourceProxy` entre MySQL Master (`:3306`) y MySQL Réplica (`:3307`), con verificación de salud al arranque (`DataSeeder`). |
| **14** | **Administración de Agentes y Perfil** | `[PARCIAL]` | `ADMIN` / `AGENTE` | `AdminController` implementa el alta con BCrypt (`POST /api/admin/agentes`) y listado (`GET /api/admin/agentes`), faltando endpoints `PUT`/`DELETE`. `PerfilAgente.jsx` renderiza los datos desde la sesión JWT sin invocar `GET /api/agente/perfil`. |
| **15** | **Módulo de Reportes Estadísticos** | `[PARCIAL]` | `ADMIN` | La vista `Reportes.jsx` se encuentra maquetada en el Frontend utilizando la constante estática `MOCK_DATA`, quedando proyectada su conexión a endpoints dedicados de exportación. |

`[PENDIENTE — Insertar capturas D2, D3, D4, D5 y D6: Dashboards ADMIN/AGENTE, Catálogo de Propiedades, Operaciones y Módulo de Tickets ITIL]`

---

#### 2.1.3 VENTAJAS Y DESVENTAJAS DE LA APLICACIÓN

*(Nota documental: En el template original este apartado figuraba con numeración duplicada `2.1.2`; se corrige a `2.1.3` para mantener la consistencia jerárquica del índice).*

##### A. Ventajas Competitivas y Técnicas
1. **Escalabilidad Horizontal de Lecturas (*Read/Write Splitting*):** La separación de tráfico SQL hacia el nodo MySQL Réplica (puerto 3307) para todas las transacciones marcadas con `@Transactional(readOnly = true)` descarga al nodo Master (puerto 3306), permitiendo soportar una alta concurrencia de consultas en el catálogo público y dashboards sin degradar las escrituras transaccionales.
2. **Integridad Transaccional y Prevención de Condiciones de Carrera:** El uso de bloqueo pesimista (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) sobre las filas de propiedades durante el registro de ventas y alquileres impide que dos asesores vendan o alquilen simultáneamente el mismo inmueble.
3. **Seguridad Robusta sin Estado (*Stateless JWT* + *Anti-IDOR*):** La arquitectura no almacena sesiones en memoria del servidor, facilitando el escalado horizontal del Backend. Además, las consultas de recursos sensibles de un agente toman su identidad directamente del `SecurityContextHolder` (token firmado), neutralizando ataques de referencia directa a objetos inseguros (*IDOR*).
4. **Alineación con Buenas Prácticas ITIL v4:** La incorporación nativa de un módulo de Gestión de Incidentes con clasificación por prioridades (`P1–P4`), tiempos objetivos de resolución (`SLA` de 2 a 72 horas) y trazabilidad del módulo afectado eleva la confiabilidad operativa de la plataforma.
5. **Calidad Verificada mediante Pruebas Automatizadas:** La existencia de **157 pruebas de integración automatizadas** con JUnit 5 y MockMvc garantiza que cualquier cambio futuro en reglas de comisiones, seguridad o flujo de tickets sea validado de forma inmediata y repetible.

##### B. Desventajas y Limitaciones Actuales
1. **Ejecución en Entorno Local:** Actualmente tanto el servidor Frontend (Vite), el Backend (Spring Boot) como los contenedores MySQL Master/Replica se ejecutan en entorno local (`localhost`). Si bien existe un `Dockerfile` en el Backend, aún no se ha contratado un proveedor de nube pública (AWS, GCP o Azure) para acceso externo en producción.
2. **Ausencia de Monitoreo Continuo Automatizado en Ejecución:** El sistema cuenta con registro de eventos estructurados mediante `SLF4J / Logback` y un *Sanity Check* de replicación al iniciar Spring Boot, pero no tiene desplegados en ejecución contenedores de Prometheus, Grafana ni Alertmanager (los cuales han sido diseñados y documentados como arquitectura propuesta de mejora en la Unidad 4 / Sesión 29).
3. **Funcionalidades en Estado Parcial:** El submódulo de `Reportes.jsx` opera con datos de demostración (`MOCK_DATA`) en el cliente, y el mantenimiento de usuarios en `AdminController` contempla creación y listado (`GET`/`POST`), quedando pendiente la edición y baja lógica (`PUT`/`DELETE`) desde la API.

---

### 2.2 DESARROLLO DE SOFTWARE

#### 2.2.1 ARQUITECTURA DE SOFTWARE

El sistema implementa una arquitectura de **Monolito Modular Desacoplado** estructurada en tres capas físicas claramente diferenciadas: **Capa de Presentación (Frontend SPA)**, **Capa de Aplicación y Lógica de Negocio (Backend API REST)** y **Capa de Persistencia Distribuida (Clúster MySQL Master-Replica)**.

![Diagrama de Arquitectura de Software y Read/Write Splitting](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/03_arquitectura_software.png)

##### Descripción de Componentes Arquitectónicos y Flujo de Datos:
1. **Capa de Presentación (React 18.2 + Vite 4.5.14 — Puerto 5173):**
   - **Enrutamiento y Carga Diferida:** `App.jsx` utiliza `React Router v6.30.6` junto con `React.lazy()` y `<Suspense>` para dividir el código en fragmentos (*Code Splitting*), reduciendo el tiempo de carga inicial.
   - **Gestión de Estado de Autenticación:** `AuthContext.jsx` administra el ciclo de vida de la sesión almacenando la información del usuario autenticado y el token JWT bajo la clave `sesion_actual`.
   - **Guardia de Navegación RBAC:** El componente `RequireRole` intercepta el acceso a las vistas administrativas y operativas, redirigiendo según el rol (`ADMIN` o `AGENTE`).
   - **Cliente HTTP Centralizado:** `apiClient.js` adjunta automáticamente la cabecera `Authorization: Bearer <JWT>` en cada petición saliente e intercepta respuestas `HTTP 401` para limpiar la sesión y redirigir a `/login`.

2. **Capa de Seguridad y Controladores REST (Spring Boot 3.3.4 — Puerto 8080):**
   - **Cadena de Filtros Spring Security 6:** Configurada en `SecurityConfig.java` bajo política `SessionCreationPolicy.STATELESS` y CORS habilitado para `http://localhost:5173`.
   - **Filtro JWT (`JwtAuthenticationFilter.java`):** Extrae el token Bearer, verifica su firma criptográfica `HMAC-SHA256` y vigencia mediante `JwtService.java`, e inyecta la identidad y autoridad (`ROLE_ADMIN` o `ROLE_AGENTE`) en el `SecurityContextHolder`.
   - **Capa de Exposición REST:** Conformada por **15 Controladores REST** que reciben y devuelven objetos de transferencia de datos (**35+ DTOs**) validados con anotaciones de **Jakarta Bean Validation** (`@Valid`, `@NotBlank`, `@Positive`, `@Email`).
   - **Manejo Centralizado de Excepciones (`GlobalExceptionHandler.java`):** Anotado con `@RestControllerAdvice`, estandariza todas las respuestas de error en formato JSON uniforme para los códigos `HTTP 400`, `401`, `403`, `404`, `409` y `500`.

3. **Capa de Servicios y Enrutamiento Dinámico (*Read/Write Splitting*):**
   - **Servicios de Negocio (12 clases `@Service`):** Definen la demarcación transaccional. Los métodos de consulta declaran `@Transactional(readOnly = true)`, mientras que los métodos de inserción, actualización o borrado declaran `@Transactional` (lectura/escritura).
   - **Proxy de Conexión Diferida (`LazyConnectionDataSourceProxy`):** En `DataSourceConfig.java`, el `RoutingDataSource` está envuelto por un `LazyConnectionDataSourceProxy`. Esto evita que Hibernate tome una conexión física antes de que Spring sincronice los atributos de la transacción.
   - **Enrutador de Origen de Datos (`RoutingDataSource.java`):** Extiende `AbstractRoutingDataSource` y sobrescribe `determineCurrentLookupKey()` inspeccionando `TransactionSynchronizationManager.isCurrentTransactionReadOnly()`:
     - Cuando `readOnly == true` → Enruta la consulta `SELECT` al pool **HikariCP Réplica** (`localhost:3307`).
     - Cuando `readOnly == false` → Enruta la sentencia `INSERT / UPDATE / DELETE` (o `SELECT ... FOR UPDATE`) al pool **HikariCP Master** (`localhost:3306`).
   - **Patrón *Read-Your-Own-Writes*:** En flujos donde el sistema escribe un registro y requiere leerlo inmediatamente dentro del mismo flujo de negocio (`ClienteService`, `ContactoService`, `SolicitudVisitaService`), la lectura posterior se mantiene sobre el nodo Master para prevenir inconsistencias por latencia de replicación asíncrona.

---

#### 2.2.2 DIAGRAMA DE CASOS DE USOS

El modelo de casos de uso UML representa las **22 funcionalidades reales** verificadas en el sistema, organizadas en 5 módulos funcionales e interactuando con los dos actores autenticados principales: **Administrador (`ADMIN`)** y **Asesor Inmobiliario (`AGENTE`)**.

![Diagrama de Casos de Uso UML](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/01_casos_de_uso_uml.png)

##### Matriz de Trazabilidad de Casos de Uso:

| Código | Caso de Uso | Actor(es) | Controlador Backend / Vista Frontend |
| :---: | :--- | :---: | :--- |
| **CU01** | Iniciar Sesión (JWT / BCrypt) | `ADMIN`, `AGENTE` | `AuthController` (`POST /api/auth/login`) / `Login.jsx` |
| **CU02** | Consultar Perfil Propio | `ADMIN`, `AGENTE` | `AgenteController` (`GET /api/agente/perfil`) / `PerfilAgente.jsx` |
| **CU03** | Gestionar Asesores Inmobiliarios | `ADMIN` | `AdminController` (`/api/admin/agentes`) / `Usuarios.jsx` |
| **CU04** | Consultar Catálogo con Filtros | `ADMIN`, `AGENTE` | `PropiedadController` (`GET /api/propiedades`) / `Propiedades.jsx` |
| **CU05** | Registrar Nueva Propiedad | `ADMIN`, `AGENTE` | `PropiedadController` (`POST /api/propiedades`) / `Propiedades.jsx` |
| **CU06** | Actualizar Propiedad y Estados | `ADMIN`, `AGENTE` | `PropiedadController` (`PUT/PATCH /api/propiedades/{id}`) / `Propiedades.jsx` |
| **CU07** | Gestionar Galería de Imágenes | `ADMIN`, `AGENTE` | `PropiedadController` (`/api/propiedades/{id}/imagenes`) / `Propiedades.jsx` |
| **CU08** | Administrar Distritos y Amenidades | `ADMIN` | `UbicacionDistritoController`, `CaracteristicaController` |
| **CU09** | Registrar Operación de Venta (Locking) | `ADMIN`, `AGENTE` | `OperacionController` (`/api/operaciones`) / `Operaciones.jsx` |
| **CU10** | Registrar Contrato de Alquiler | `ADMIN`, `AGENTE` | `AlquilerController` (`/api/alquileres`) / `Alquileres.jsx` |
| **CU11** | Visualizar Dashboard Global y Ranking | `ADMIN` | `DashboardController` (`GET /api/dashboard/admin`) / `Dashboard.jsx` |
| **CU12** | Consultar Dashboard Personal de Asesor | `AGENTE` | `DashboardController` (`GET /api/dashboard/agente`) / `DashboardAgente.jsx` |
| **CU13** | Liquidar y Resumir Comisiones Globales | `ADMIN` | `ComisionController` (`/api/comisiones/resumen`, `/pagar`) / `Comisiones.jsx` |
| **CU14** | Consultar Comisiones Personales | `AGENTE` | `ComisionController` (`GET /api/comisiones`) / `ComisionesAgente.jsx` |
| **CU15** | Gestionar Clientes y Leads (Anti-IDOR) | `ADMIN`, `AGENTE` | `ClienteController` (`/api/clientes`) / `Clientes.jsx` |
| **CU16** | Registrar Seguimiento de Contactos | `ADMIN`, `AGENTE` | `ContactoController` (`/api/contactos/{id}/seguimientos`) / `ContactosAgente.jsx` |
| **CU17** | Asignar Contactos a Asesores | `ADMIN` | `ContactoController` (`PUT /api/contactos/{id}/asignar`) |
| **CU18** | Gestionar Solicitudes de Visita | `ADMIN`, `AGENTE` | `SolicitudVisitaController` (`/api/visitas`) / `Visitas.jsx` |
| **CU19** | Reportar Ticket de Incidencia (SLA) | `ADMIN`, `AGENTE` | `TicketController` (`POST /api/tickets`) / `FormularioIncidente.jsx` |
| **CU20** | Consultar Mis Tickets Reportados | `AGENTE` | `TicketController` (`GET /api/tickets`) / `Incidentes.jsx` |
| **CU21** | Administrar y Asignar Tickets ITIL | `ADMIN` | `TicketController` (`PUT /api/tickets/{id}`) / `DetalleTicket.jsx` |
| **CU22** | Eliminar Ticket de Incidencia | `ADMIN` | `TicketController` (`DELETE /api/tickets/{id}`) / `Incidentes.jsx` |

---

#### 2.2.3 DIAGRAMA DE BASE DE DATOS

El esquema de base de datos `inmobiliaria_db` está compuesto exactamente por **16 tablas relacionales** definidas en `backend/schema_v1.sql` (13 tablas de negocio inmobiliario) y `backend/schema_tickets.sql` (3 tablas del módulo ITIL de gestión de incidentes). Cuenta con **27 claves foráneas (`FOREIGN KEY`)**, **26 restricciones de dominio (`CHECK`)** e índices B-Tree para optimizar los tiempos de respuesta en búsquedas y filtrados.

![Diagrama Entidad-Relación (DER) — 16 Tablas MySQL](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/02_entidad_relacion.png)

##### Diccionario de Datos de las 16 Tablas Reales:

| N° | Nombre Exacto de Tabla (DDL) | Clave Primaria (PK) | Claves Foráneas (FK) | Descripción y Reglas de Integridad |
| :-: | :--- | :--- | :--- | :--- |
| **1** | `usuarios` | `id` (`BIGINT`) | *Ninguna* | Almacena administradores y agentes (`email UNIQUE`, `password_hash` BCrypt, `rol IN ('ADMIN','AGENTE')`, `activo`). |
| **2** | `ubicaciones_distritos` | `id` (`BIGINT`) | *Ninguna* | Catálogo normalizado de distritos (`nombre`, `provincia`, `departamento`). |
| **3** | `caracteristicas` | `id` (`BIGINT`) | *Ninguna* | Catálogo maestro de amenidades de inmuebles (`nombre`, `categoria`). |
| **4** | `propiedades` | `id` (`BIGINT`) | `distrito_id` → `ubicaciones_distritos(id)`<br>`agente_id` → `usuarios(id)` | Entidad central de inmuebles (`operacion IN ('Venta','Alquiler')`, `precio > 0`, `moneda IN ('USD','PEN')`, `estado`). |
| **5** | `propiedad_imagenes` | `id` (`BIGINT`) | `propiedad_id` → `propiedades(id)` | Galería de fotos asociadas a una propiedad con orden y flag `es_principal`. |
| **6** | `propiedad_caracteristicas` | `propiedad_id`, `caracteristica_id` | `propiedad_id` → `propiedades(id)`<br>`caracteristica_id` → `caracteristicas(id)` | Tabla asociativa que resuelve la relación N:M entre propiedades y características. |
| **7** | `clientes` | `id` (`BIGINT`) | `agente_id` → `usuarios(id)`<br>`propiedad_interes_id` → `propiedades(id)` | Cartera CRM de clientes (`tipo IN ('Comprador','Vendedor','Inquilino','Propietario')`, `estado`). |
| **8** | `contactos` | `id` (`BIGINT`) | `cliente_id` → `clientes(id)`<br>`propiedad_id` → `propiedades(id)`<br>`agente_id` → `usuarios(id)` | Consultas y leads captados por canales web/telefónicos (`tipo`, `canal`, `estado`). |
| **9** | `seguimientos_contacto` | `id` (`BIGINT`) | `contacto_id` → `contactos(id)`<br>`agente_id` → `usuarios(id)` | Historial inmutable de notas y gestiones realizadas sobre cada contacto. |
| **10** | `solicitudes_visita` | `id` (`BIGINT`) | `cliente_id` → `clientes(id)`<br>`propiedad_id` → `propiedades(id)`<br>`agente_id` → `usuarios(id)` | Solicitudes de citas presenciales (`fecha_preferida`, `franja_horaria`, `estado`). |
| **11** | `operaciones` | `id` (`BIGINT`) | `cliente_id` → `clientes(id)`<br>`propiedad_id` → `propiedades(id)`<br>`agente_id` → `usuarios(id)` | Registro de ventas inmobiliarias (`monto`, `moneda`, `fecha_operacion`, `estado`). |
| **12** | `alquileres` | `id` (`BIGINT`) | `cliente_id` → `clientes(id)`<br>`propiedad_id` → `propiedades(id)` | Contratos de arrendamiento (`fecha_inicio`, `fecha_fin`, `monto_mensual`, `deposito_garantia`, `estado`). |
| **13** | `comisiones` | `id` (`BIGINT`) | `operacion_id` → `operaciones(id)`<br>`alquiler_id` → `alquileres(id)`<br>`agente_id` → `usuarios(id)` | Liquidaciones de comisiones (`tipo_operacion`, `monto_base`, `porcentaje`, `monto_comision`, `estado`). |
| **14** | `prioridades` | `id` (`INT`) | *Ninguna* | Catálogo ITIL de criticidad con SLA en horas: `P1 - Crítica` (2h), `P2 - Alta` (8h), `P3 - Media` (24h), `P4 - Baja` (72h). |
| **15** | `estados_ticket` | `id` (`INT`) | *Ninguna* | Estados ITIL: `Nuevo`, `En Proceso`, `En Espera`, `Resuelto` y `Cerrado` (`es_terminal`, `orden`). |
| **16** | `tickets` | `id` (`BIGINT`) | `prioridad_id` → `prioridades(id)`<br>`estado_id` → `estados_ticket(id)`<br>`usuario_reporta_id` → `usuarios(id)`<br>`usuario_asignado_id` → `usuarios(id)` | Registro de incidentes con código único `INC-YYYY-XXXX`, `modulo_afectado`, `tipo_incidente` y tiempos de resolución. |

---

#### 2.2.4 DETALLES DEL DESARROLLO

##### 2.2.4.1 LENGUAJE DE PROGRAMACIÓN

| Capa del Sistema | Lenguaje | Versión Exacta Verificada | Uso en el Proyecto |
| :--- | :--- | :--- | :--- |
| **Backend** | Java | **OpenJDK 21.0.12.1 LTS** (2026-08-18) | Lógica de negocio, controladores REST, seguridad JWT, enrutamiento JDBC y suite de pruebas JUnit 5. |
| **Frontend** | JavaScript (ES2022+) / JSX | Ejecutado sobre **Node.js v18.19.1** | Componentes funcionales React, Hooks personalizados (`useAuth`), servicios HTTP y estados de UI. |
| **Estilos e Interfaz** | CSS3 / HTML5 | Estándar W3C | Diseño modular por componente (`Navbar.css`, `PropertyCard.css`, `admin.css`), grillas responsivas y variables de tema Century 21. |
| **Base de Datos** | SQL (DDL / DML) | **MySQL 8.0** | Definición de las 16 tablas, claves foráneas, restricciones `CHECK`, índices B-Tree y semillas de datos (`data.sql`, `data_tickets.sql`). |

---

##### 2.2.4.2 LIBRERÍAS, FRAMEWORKS Y OTROS

###### A. Dependencias del Backend (`backend/pom.xml`)

| Librería / Framework | ArtifactId | Versión | Propósito Técnico |
| :--- | :--- | :---: | :--- |
| **Spring Boot Starter Parent** | `spring-boot-starter-parent` | `3.3.4` | Gestión centralizada de dependencias y configuración autoconfigurable. |
| **Spring Web** | `spring-boot-starter-web` | `3.3.4` | Exposición de los 15 controladores RESTful, serialización Jackson JSON y servidor Tomcat embebido. |
| **Spring Data JPA / Hibernate** | `spring-boot-starter-data-jpa` | `3.3.4` | Mapeo Objeto-Relacional (ORM), repositorios JPA, transacciones declarativas y bloqueo pesimista. |
| **Spring Security** | `spring-boot-starter-security` | `3.3.4` (Sec 6) | Cadena de filtros de seguridad, protección de endpoints `@PreAuthorize` y `BCryptPasswordEncoder`. |
| **Jakarta Bean Validation** | `spring-boot-starter-validation` | `3.3.4` | Validación declarativa de DTOs de entrada (`@Valid`, `@NotNull`, `@Size`, `@Email`). |
| **JJWT (Java JWT)** | `jjwt-api`, `jjwt-impl`, `jjwt-jackson` | `0.12.6` | Generación, firma criptográfica `HMAC-SHA256` y parseo de tokens JWT. |
| **MySQL Connector/J** | `mysql-connector-j` | `8.x` (Managed) | Driver JDBC tipo 4 para conectividad con los contenedores MySQL Master y Réplica. |
| **HikariCP** | Incluido en `starter-data-jpa` | `5.x` (Managed) | Pool de conexiones JDBC de alto rendimiento para las fuentes de datos Master y Réplica. |
| **Spring Boot Starter Test & Security Test** | `spring-boot-starter-test`, `spring-security-test` | `3.3.4` | Ejecución de las 157 pruebas de integración con JUnit 5, MockMvc y `@WithMockUser`. |

###### B. Dependencias del Frontend (`front/package.json` y `front/package-lock.json`)

| Librería / Paquete | Declarado (`package.json`) | Resuelto (`package-lock.json`) | Propósito Técnico |
| :--- | :---: | :---: | :--- |
| **React** | `^18.2.0` | `18.2.0` | Construcción declarativa de la interfaz de usuario basada en componentes y Hooks. |
| **React DOM** | `^18.2.0` | `18.2.0` | Renderizado del árbol virtual DOM en el navegador. |
| **React Router DOM** | `^6.30.6` | `6.30.6` | Enrutamiento SPA del lado del cliente y protección de rutas mediante `RequireRole`. |
| **Vite** | `^4.4.5` | **`4.5.14`** | Empaquetador ESM ultrarrápido (*bundler*) y servidor de desarrollo con Hot Module Replacement (HMR). |
| **@vitejs/plugin-react** | `^4.0.3` | **`4.7.0`** | Soporte de Fast Refresh y compilación JSX para React en Vite. |
| **ESLint** | `^8.45.0` | `8.45.0` | Análisis estático de código JavaScript/JSX para mantener estándares de calidad. |

---

##### 2.2.4.3 BASE DE DATOS

La persistencia se ejecuta sobre **MySQL 8.0** desplegado en dos contenedores Docker independientes que conforman un clúster de replicación asíncrona **Master-Replica**:

| Parámetro | Nodo Master (Escritura) | Nodo Réplica (Lectura) |
| :--- | :--- | :--- |
| **Nombre del Contenedor Docker** | `inmobiliaria_db` | `inmobiliaria_db_replica` |
| **Puerto Expuesto en Host** | `3306` (`0.0.0.0:3306->3306/tcp`) | `3307` (`0.0.0.0:3307->3306/tcp`) |
| **Identificador de Servidor** | `server_id = 1` | `server_id = 2` |
| **Modo de Acceso** | Lectura / Escritura (`read_only = 0`) | Solo Lectura (`read_only = 1`, `super_read_only = 1`) |
| **Esquema de Base de Datos** | `inmobiliaria_db` (16 tablas) | `inmobiliaria_db` (16 tablas idénticas) |
| **Estado de Hilos de Replicación** | Emisor de Binary Log (`mysql-bin`) | `Replica_IO_Running: Yes`, `Replica_SQL_Running: Yes` |
| **Desfase de Replicación** | N/A (Origen) | `Seconds_Behind_Source: 0` |
| **Integridad de Datos Verificada** | 180 registros semilla (`CHECKSUM TABLE` idéntico) | 180 registros semilla (`CHECKSUM TABLE` idéntico) |

`[PENDIENTE — Insertar captura D13 y D15: Contenedores Docker corriendo (docker ps) y estado SHOW REPLICA STATUS]`

---

##### 2.2.4.4 IDE O HERRAMIENTAS

Todas las herramientas utilizadas fueron verificadas directamente sobre la estación de trabajo del proyecto:

| Categoría | Herramienta | Versión Verificada en el Entorno | Función en el Proyecto |
| :--- | :--- | :--- | :--- |
| **Sistema Operativo** | **Linux Mint** | `22.3 (Zena)` (Base Ubuntu 24.04 LTS) | Sistema operativo anfitrión de desarrollo y pruebas. |
| **IDE Backend** | **IntelliJ IDEA** | Instalado en `~/.local/bin/idea` | Desarrollo, depuración y refactorización del proyecto Java / Spring Boot. |
| **Editor Frontend** | **Visual Studio Code** | `1.129.1` | Desarrollo de componentes React, estilos CSS y consumo de servicios REST. |
| **Motor de Contenedores** | **Docker Engine (CLI)** | `29.7.2, build a7dcaa6` | Ejecución nativa de los contenedores `inmobiliaria_db` e `inmobiliaria_db_replica` (sin Docker Desktop). |
| **Orquestación Docker** | **Docker Compose Plugin** | `v5.5.0` (`docker compose`) | Gestión de servicios de contenedores desde la terminal. |
| **Gestor de Construcción Backend** | **Apache Maven** | `3.9.16` | Compilación, empaquetado y ejecución del reporte de pruebas Maven Surefire. |
| **Gestor de Paquetes Frontend** | **npm** (sobre Node.js) | `npm 9.2.0` / `Node v18.19.1` | Instalación de paquetes y ejecución de scripts `npm run dev` y `npm run build`. |
| **Control de Versiones** | **Git** + **GitHub** | `git version 2.43.0` | Gestión de ramas (`main`, `develop`, `feature/*`), commits y Pull Requests. |

---

##### 2.2.4.5 SERVIDOR LOCAL O ONLINE

El sistema se ejecuta actualmente bajo una configuración de **servidores locales** interconectados en la máquina de desarrollo:
1. **Servidor Web Frontend (Local):** Servidor de desarrollo de **Vite 4.5.14** escuchando en `http://localhost:5173` (con compilación de producción validada mediante `vite build` generando artefactos estáticos optimizados en `front/dist/` en 1.54 segundos).
2. **Servidor de Aplicaciones Backend (Local):** Servidor **Apache Tomcat 10.1.x embebido** dentro de Spring Boot 3.3.4 escuchando en `http://localhost:8080`, configurado mediante variables de entorno con valores por defecto seguros en `application.properties`.
3. **Servidores de Base de Datos (Contenedores Locales Docker):** Instancias MySQL 8.0 aisladas en red Docker y mapeadas a los puertos locales `3306` (Master) y `3307` (Réplica).
4. **Preparación para Despliegue Online / Contenerizado:** El proyecto cuenta con el archivo `backend/Dockerfile` configurado sobre imagen de Java 21 para empaquetar el micro-artefacto `.jar` y desplegarlo en servicios cloud (como Railway, Render, AWS ECS o Google Cloud Run) en futuras etapas.

---

## 3. DOCUMENTACIÓN

### 3.1 DESCRIPCIÓN SCRUM TEAM

El proyecto se gestionó aplicando el marco de trabajo ágil **Scrum**, distribuyendo las responsabilidades técnicas, de calidad y de gestión entre los integrantes del equipo:

| Integrante | Correo / Usuario Git | Rol Scrum | Responsabilidades Principales en el Proyecto |
| :--- | :--- | :---: | :--- |
| **Gerson** | `neyswollas@gmail.com` (`Gerson`, `Gerson350`, `gerson-13`) | **Scrum Master / Tech Lead Full-Stack** | Diseño de arquitectura Spring Boot + React, configuración de replicación MySQL Master/Replica y `RoutingDataSource`, seguridad JWT/RBAC, integración de módulos y batería de 157 pruebas automatizadas. |
| `[PENDIENTE: Integrante 2]` | `[PENDIENTE]` | **Product Owner / Analista Funcional** | Definición y priorización del Product Backlog, criterios de aceptación de historias de usuario, validación de reglas de negocio Century 21 y pruebas de aceptación. |
| `[PENDIENTE: Integrante 3]` | `[PENDIENTE]` | **Developer Frontend / UX** | Maquetación de vistas React, diseño responsivo CSS, componentes reutilizables (`AdminLayout`, `PropertyCard`, `Modal`) y pruebas de usabilidad. |
| `[PENDIENTE: Integrante 4]` | `[PENDIENTE]` | **Developer Backend / QA & BD** | Modelado relacional de las 16 tablas, scripts semilla SQL, módulo de gestión de incidentes ITIL y documentación técnica de entregables. |

> **Nota para edición final:** Completar los nombres y correos exactos de los integrantes del grupo antes de la impresión física.

---

### 3.2 RESUMEN DEL CUADRO DE SPRINTS

A partir de los hitos verificados en el historial del repositorio Git y la evolución de las unidades del curso, el desarrollo del sistema se estructuró en los siguientes **3 Sprints principales** más una fase de auditoría y aseguramiento de calidad:

| Sprint | Período (Según Hitos Git) | Objetivo del Sprint (*Sprint Goal*) | Entregables y Módulos Completados | Estado |
| :---: | :---: | :--- | :--- | :---: |
| **Sprint 1** | `14/08/2026` – `27/08/2026`<br>*(Fechas formales de ceremonia: `[PENDIENTE confirmar]`)* | Construir la arquitectura base del Frontend y la maquetación de las interfaces públicas y administrativas. | • Inicialización del repositorio y flujo Git (`main`, `develop`, `feature/maquetacion-frontend`).<br>• Maquetación de vistas públicas (`Home`, `Properties`, `PropertyDetail`, `About`, `Contact`, `Login`).<br>• Componentes base (`Navbar`, `Footer`, `PropertyCard`, `Pagination`) y cierre del **Pull Request #11**. | **100% Completado** |
| **Sprint 2** | `05/09/2026` – `21/09/2026`<br>*(Fechas formales de ceremonia: `[PENDIENTE confirmar]`)* | Implementar el Backend Spring Boot, el modelo relacional de datos, la escalabilidad por replicación MySQL y la seguridad JWT. | • Estructura base del proyecto Backend en Spring Boot 3.3.4 y Java 21 (`17fd5f7`).<br>• Estructuración DDL inicial (`schema_v1.sql`) con FKs, índices B-Tree y constraints `CHECK` (`c79e5bd`).<br>• Implementación de replicación MySQL Master-Replica (`3306`/`3307`) y *Read/Write Splitting* con `RoutingDataSource` (`8f7ea42`).<br>• Autenticación stateless JWT (`JwtService`, `JwtAuthenticationFilter`) y RBAC con Spring Security 6 (`1fe13d3`). | **100% Completado** |
| **Sprint 3** | `22/09/2026` – `05/10/2026` *(y estabilización posterior)* | Integrar de extremo a extremo los módulos de negocio inmobiliario, comisiones, CRM, módulo de tickets ITIL y suite de pruebas. | • Integración Full-Stack de Propiedades, Distritos y Características (`92586bd`).<br>• Módulos de Operaciones de Venta, Contratos de Alquiler y cálculo de Comisiones (3% / 100%).<br>• Módulos CRM (Clientes, Contactos, Seguimientos, Solicitudes de Visita) y Dashboards `ADMIN`/`AGENTE`.<br>• Módulo de Gestión de Incidentes ITIL (`tickets`, `estados_ticket`, `prioridades` con SLA) y suite de **157 pruebas de integración**. | **100% Completado** |

---

### 3.3 RESUMEN DEL MONDAY

El seguimiento de tareas, asignación de responsables y control del flujo de trabajo (*To Do*, *In Progress*, *Done*) de cada Sprint fue gestionado en la plataforma **Monday.com**, alineando las tarjetas del tablero con los módulos descritos en el apartado 3.2.

`[PENDIENTE — Insertar captura D8: Tablero Monday.com mostrando los grupos de Sprint 1, Sprint 2 y Sprint 3, responsables y estados de las tareas]`

---

### 3.4 RESUMEN DEL GITLAB / GITHUB

El control de versiones del código fuente se gestionó mediante **Git** utilizando una estrategia de ramificación basada en `main` (rama estable), `develop` (rama de integración continua) y ramas de funcionalidad como `feature/maquetacion-frontend`.

- **Ramas verificadas en el repositorio:** `main`, `develop`, `remotes/origin/feature/maquetacion-frontend`.
- **Total de Commits verificados:** 13 commits registrados en el historial.

#### 3.4.1 RESUMEN COMMITS

A continuación se presenta el registro cronológico exacto extraído directamente del repositorio Git del proyecto (`git log --all`):

| N° | Hash Corto | Fecha Exacta | Autor | Rama / Contexto | Mensaje del Commit y Alcance |
| :-: | :---: | :---: | :--- | :---: | :--- |
| 1 | `cfe68e7` | 2026-08-14 | `Gerson350` | `main` | `Initial commit` — Creación del repositorio del proyecto. |
| 2 | `d8347cf` | 2026-08-17 | `Gerson350` | `main` | `Create .gitignore` — Reglas de exclusión para `node_modules`, `target` e IDEs. |
| 3 | `5cc82db` | 2026-08-24 | `gerson-13` | `feature/maquetacion-frontend` | `feat: desarrollo inicial del front-end` — Estructura inicial React + Vite. |
| 4 | `7275e35` | 2026-08-27 | `gerson-13` | `feature/maquetacion-frontend` | `docs: documentar maquetacion front-end` — Documentación de vistas iniciales. |
| 5 | `1182a30` | 2026-08-27 | `Gerson350` | `develop` | `Merge pull request #11 from gerson-13/feature/maquetacion-frontend` — Integración de maquetación. |
| 6 | `6f5c5c7` | 2026-09-05 | `Gerson` | `develop` | `Actualizacion del frontend` — Ajustes en componentes y estilos (7 archivos modificados). |
| 7 | `2508c06` | 2026-09-05 | `Gerson` | `develop` | `Datos actualizados correctamente` — Sincronización de catálogos iniciales. |
| 8 | `17fd5f7` | 2026-09-10 | `Gerson` | `develop` | `Creacion estructura inicial del backend` — Inicialización del proyecto Maven Spring Boot. |
| 9 | `c79e5bd` | 2026-09-14 | `Gerson` | `develop` | `feat(db): estructuracion DDL inicial con FKs, indices B-Tree y constraints` (+540 líneas en 6 archivos). |
| 10 | `8f7ea42` | 2026-09-17 | `Gerson` | `develop` | `feat(db): implementacion de replicacion mysql master-replica y read-write splitting en spring boot` (+360 líneas en 10 archivos). |
| 11 | `1fe13d3` | 2026-09-21 | `Gerson` | `develop` | `Implementacion de seguridad y autenticacion JWT` (+1,652 líneas en 27 archivos). |
| 12 | `92586bd` | 2026-10-04 | `Gerson` | `develop` | `feat: integración de propiedades, distritos y características` (+4,989 líneas en 51 archivos: módulos backend, frontend, BD y pruebas). |
| 13 | `cb4e3de` | 2026-10-05 | `Gerson` | `develop` | `chore: ajustes del proyecto` — Depuración y estabilización general (23 archivos). |

`[PENDIENTE — Insertar captura D9: Pestaña de Commits y Gráfico de Contribuciones en GitHub/GitLab]`

---

#### 3.4.2 RESUMEN ISSUES

*(Nota documental: En el template original este apartado figuraba con numeración `3.2.2`; se corrige a `3.4.2` por pertenecer a la sección `3.4`).*

Durante el ciclo de desarrollo y las auditorías técnicas se gestionaron integraciones y resoluciones de incidencias clave:
1. **Pull Request #11 (`feature/maquetacion-frontend` → `develop`):** Revisión e integración de la maquetación completa de las vistas públicas y administrativas del Frontend en React.
2. **Corrección de Reconocimiento de Roles RBAC en Módulo de Incidentes (`Incidentes.jsx`):** Durante la auditoría técnica de las Sesiones 27 y 28 se detectó que `Incidentes.jsx` intentaba determinar el rol leyendo una clave inexistente en `localStorage` (`userInfo`), ocasionando que el perfil `ADMIN` no visualizara los botones de edición y eliminación de tickets. Se corrigió el componente para consumir el Hook oficial `useAuth()` (`const { usuario } = useAuth(); const esAdmin = usuario?.rol === 'ADMIN';`), restableciendo los privilegios del administrador sin alterar la restricción del rol `AGENTE`.
3. **Mitigación de Latencia de Replicación (*Read-Your-Own-Writes*):** Ajuste en los servicios de Clientes, Contactos y Solicitudes de Visita para garantizar que las lecturas inmediatas posteriores a una inserción consulten el nodo Master antes de delegar en la Réplica.

`[PENDIENTE — Insertar captura D10: Pestaña de Issues y Pull Requests en el repositorio remoto GitHub/GitLab]`

---

### 3.5 RESUMEN DE PRUEBAS

#### 3.5.1 PRUEBAS UNITARIAS Y DE INTEGRACIÓN AUTOMATIZADAS

> **Nota Metodológica:** Si bien el formato estándar del informe titula este apartado *"3.5.1 Pruebas Unitarias"*, desde el punto de vista de ingeniería de software la suite automatizada implementada en el proyecto corresponde a **Pruebas de Integración de Capa Completa (`@SpringBootTest` + `@AutoConfigureMockMvc`)** y **Pruebas de Contexto/Smoke**. En lugar de aislar clases con mocks sintéticos, estas pruebas levantan el contexto real de Spring Boot, ejecutan la cadena de filtros de Spring Security y verifican las respuestas HTTP/JSON y la persistencia real.

La ejecución de `mvn test` mediante **Maven Surefire** sobre las **13 clases de prueba** arroja un resultado de **157 pruebas ejecutadas, 0 fallos, 0 errores y 0 omitidas (`BUILD SUCCESS`)**:

| N° | Clase de Prueba (`src/test/java/com/inmobiliaria/backend/`) | Tipo de Prueba | N° de Tests | Errores / Fallos | Alcance Técnico Evaluado |
| :-: | :--- | :---: | :---: | :---: | :--- |
| **1** | `ComisionControllerTests` | Integración (`MockMvc`) | **30** | `0 / 0` | Cálculo automático de comisiones en venta (3%) y alquiler (100%), multimoneda (`USD`/`PEN`), resumen, pago, cancelación y control de acceso por rol. |
| **2** | `ClienteControllerTests` | Integración (`MockMvc`) | **17** | `0 / 0` | CRUD de clientes, validaciones de DTOs, segregación de cartera por agente (Anti-IDOR) y búsqueda. |
| **3** | `PropiedadControllerTests` | Integración (`MockMvc`) | **13** | `0 / 0` | Listado con filtros, creación, actualización, cambio de estado de inmueble y gestión de galería de imágenes (`propiedad_imagenes`). |
| **4** | `TicketControllerTests` | Integración (`MockMvc`) | **13** | `0 / 0` | Ciclo ITIL completo: catálogos de prioridades (SLA) y estados, generación de código `INC-YYYY-XXXX`, creación, actualización y restricción de borrado solo para `ADMIN`. |
| **5** | `CaracteristicaControllerTests` | Integración (`MockMvc`) | **11** | `0 / 0` | Consulta y mantenimiento del catálogo de amenidades y validación de permisos `ROLE_ADMIN`. |
| **6** | `ContactoControllerTests` | Integración (`MockMvc`) | **11** | `0 / 0` | Registro público de leads (`POST /api/public/contactos`), reutilización de cliente por email, asignación a agente y bitácora de seguimientos. |
| **7** | `OperacionControllerTests` | Integración (`MockMvc`) | **11** | `0 / 0` | Registro de operaciones de venta, transición de estado de propiedad, bloqueo concurrente y validaciones de negocio. |
| **8** | `AlquilerControllerTests` | Integración (`MockMvc`) | **10** | `0 / 0` | Creación y actualización de contratos de alquiler, validación de fechas de vigencia y estados del contrato. |
| **9** | `DashboardControllerTests` | Integración (`MockMvc`) | **10** | `0 / 0` | Verificación de métricas globales en `/api/dashboard/admin` y métricas personalizadas en `/api/dashboard/agente`. |
| **10** | `SecurityTests` | Integración / Seguridad | **10** | `0 / 0` | Autenticación JWT válida e inválida, expiración/manipulación de firma, denegación `401`/`403` y protección RBAC. |
| **11** | `DistritoControllerTests` | Integración (`MockMvc`) | **9** | `0 / 0` | Consulta del catálogo normalizado `ubicaciones_distritos` y validaciones de integridad. |
| **12** | `SolicitudVisitaControllerTests` | Integración (`MockMvc`) | **9** | `0 / 0` | Registro público de visitas (`POST /api/public/visitas`), validación de propiedad existente y confirmación/cancelación por el agente. |
| **13** | `BackendApplicationTests` | Contexto / Smoke | **3** | `0 / 0` | Carga del contexto de Spring Boot y verificación del enrutamiento `RoutingDataSource` Master/Replica. |
| | **TOTAL VERIFICADO (SUREFIRE XML)** | **Integración + Smoke** | **157** | **0 Errores / 0 Fallos** | **100% de aprobación (`BUILD SUCCESS`)** |

`[PENDIENTE — Insertar captura D7: Terminal mostrando la ejecución exitosa de mvn test con 157 tests y BUILD SUCCESS]`

---

#### 3.5.2 PRUEBAS DE USABILIDAD

*(Nota documental: En el template original este apartado figuraba con numeración duplicada `3.5.1`; se corrige a `3.5.2`).*

Las pruebas de usabilidad se ejecutaron de manera **manual y exploratoria** sobre el navegador web interactuando con el sistema en vivo (`http://localhost:5173`), evaluando la consistencia visual, la prevención de errores y la adecuación de las vistas a cada rol de usuario:

| ID Prueba | Escenario de Usabilidad Evaluado | Rol | Resultado Obtenido | Estado |
| :---: | :--- | :---: | :--- | :---: |
| **USU-01** | **Inicio de sesión y redirección inteligente por rol:** Al ingresar credenciales de `ADMIN` redirige al Dashboard General; al ingresar como `AGENTE` redirige a su Dashboard Personal; ante credenciales erróneas muestra mensaje claro sin recargar la página. | Ambos | Navegación fluida y retroalimentación visual inmediata en `Login.jsx`. | **Aprobado** |
| **USU-02** | **Diferenciación de menú lateral y acciones según rol (`AdminLayout` y `useAuth`):** En `Incidentes.jsx`, el usuario `ADMIN` visualiza los botones de *Editar*, *Cambiar Estado/Asignar* y *Eliminar*, mientras que el `AGENTE` solo visualiza *Nuevo Ticket* y *Ver Detalle* de sus propios tickets. | Ambos | Los controles no permitidos se ocultan limpiamente evitando confusión al usuario operativo. | **Aprobado** |
| **USU-03** | **Búsqueda, filtrado y paginación en listados extensos:** Uso de `SearchBar`, filtros por estado/distrito y `AdminPagination` en Propiedades, Clientes y Tickets. | Ambos | Respuesta instantánea, conservación de filtros y presentación del componente `EmptyState` cuando no existen coincidencias. | **Aprobado** |
| **USU-04** | **Prevención de acciones destructivas accidentales:** Al intentar eliminar una propiedad, operación o ticket, se despliega el diálogo modal `ConfirmDialog` solicitando confirmación explícita. | `ADMIN` | Se previene la pérdida accidental de registros críticos. | **Aprobado** |
| **USU-05** | **Formulario público de Contacto y Solicitud de Visita:** Envío de consulta desde la ficha de una propiedad (`PropertyDetail.jsx`) con validación de campos obligatorios (email, teléfono, fecha preferida y franja horaria). | Público | Confirmación visual en pantalla y reflejo inmediato del lead en la bandeja del asesor asignado. | **Aprobado** |

---

#### 3.5.3 PRUEBAS DE SEGURIDAD

*(Nota documental: En el template original este apartado figuraba con numeración errónea `2.5.1`; se corrige a `3.5.3`).*

La seguridad de la aplicación fue validada de forma automatizada mediante la clase `SecurityTests.java` (10 pruebas de integración con `MockMvc`) y de forma transversal en las demás suites de controladores:

| ID Control | Vector / Mecanismo de Seguridad Evaluado | Implementación en el Sistema | Resultado de la Prueba |
| :---: | :--- | :--- | :---: |
| **SEG-01** | **Acceso no autenticado a endpoints protegidos** | Peticiones sin cabecera `Authorization: Bearer <token>` a `/api/propiedades`, `/api/operaciones`, `/api/tickets`, etc. son interceptadas por Spring Security. | Rechazo con `HTTP 401 Unauthorized` / `403 Forbidden`. |
| **SEG-02** | **Manipulación o falsificación de Token JWT** | `JwtService` verifica la firma criptográfica `HMAC-SHA256` con la clave secreta del servidor y valida el claim `exp` (24 horas). Tokens alterados o expirados son descartados en `JwtAuthenticationFilter`. | Rechazo inmediato sin poblar `SecurityContextHolder`. |
| **SEG-03** | **Control de Acceso Basado en Roles (RBAC) — Prevención de Escalamiento Vertical** | Un token válido con rol `ROLE_AGENTE` que intenta invocar endpoints exclusivos de `ROLE_ADMIN` (`/api/admin/agentes`, `/api/dashboard/admin`, `DELETE /api/tickets/{id}`, liquidación de comisiones) es bloqueado por `@PreAuthorize("hasRole('ADMIN')")`. | Rechazo con `HTTP 403 Forbidden` (mapeado uniformemente por `GlobalExceptionHandler`). |
| **SEG-04** | **Prevención de Referencia Directa a Objetos Inseguros (Anti-IDOR — Escalamiento Horizontal)** | En `ClienteService`, `ContactoService`, `ComisionService`, `TicketService` y `DashboardController`, el backend ignora cualquier ID de agente enviado por el cliente y resuelve el usuario exclusivamente desde `SecurityContextHolder.getContext().getAuthentication().getName()`. | Un agente **no puede** leer ni modificar clientes, comisiones ni tickets pertenecientes a otro agente. |
| **SEG-05** | **Almacenamiento Seguro de Credenciales** | Todas las contraseñas en la tabla `usuarios` (`password_hash`) se almacenan cifradas mediante `BCryptPasswordEncoder` con factor de costo 10 (`$2a$10$...`). Ningún DTO de respuesta (`AgenteResponseDTO`) expone el hash de contraseña. | Cero exposición de credenciales en base de datos y respuestas JSON. |
| **SEG-06** | **Protección de Integridad en Nodo Réplica MySQL** | El contenedor `inmobiliaria_db_replica` (puerto 3307) tiene activadas las banderas `read_only = 1` y `super_read_only = 1` a nivel de motor MySQL. | Cualquier intento de escritura accidental fuera del Master es bloqueado por el propio motor de BD. |

---

## 4. CONCLUSIONES

1. **Integración Funcional de las 3 Capas:** Se logró desarrollar e integrar satisfactoriamente el **Sistema Web de Gestión Inmobiliaria Century 21**, conectando de forma fluida la capa de presentación en **React 18.2 + Vite 4.5.14**, la capa lógica de servicios REST en **Spring Boot 3.3.4 + Java 21 LTS** y la capa de persistencia en **MySQL 8.0**, cubriendo el ciclo completo desde la captación pública de prospectos y visitas hasta el cierre de ventas, contratos de alquiler y liquidación de comisiones en dólares (`USD`) y soles (`PEN`).
2. **Escalabilidad y Rendimiento en Base de Datos:** La implementación de una topología de replicación asíncrona **MySQL Master (puerto 3306) / Réplica (puerto 3307)** sobre contenedores Docker Engine, acoplada al mecanismo de **Read/Write Splitting** mediante `RoutingDataSource` y `LazyConnectionDataSourceProxy`, demostró ser una solución eficaz para distribuir la carga de trabajo: las consultas de lectura (`@Transactional(readOnly = true)`) se atienden desde la Réplica sin bloquear las operaciones transaccionales de escritura en el Master, manteniendo un desfase de replicación de `0 segundos` y garantizando la consistencia mediante bloqueo pesimista (`PESSIMISTIC_WRITE`) y el patrón *Read-Your-Own-Writes*.
3. **Confiabilidad, Seguridad y Gobernanza ITIL:** El sistema cumple con altos estándares de seguridad empresarial al combinar autenticación stateless mediante **JWT (HMAC-SHA256)**, cifrado de contraseñas con **BCrypt**, autorización granular **RBAC** (`ADMIN` y `AGENTE`) y controles **Anti-IDOR**. Asimismo, la incorporación del módulo de **Gestión de Incidentes y Registro de Tickets basado en ITIL** (con codificación `INC-YYYY-XXXX`, 5 estados de ciclo de vida y acuerdos de nivel de servicio SLA de 2h a 72h según prioridades P1–P4) dota a la organización de una herramienta formal para garantizar la continuidad operativa.
4. **Calidad Demostrada con Evidencia Automatizada:** La confiabilidad funcional y técnica de la plataforma quedó respaldada de manera objetiva mediante la ejecución de **157 pruebas de integración automatizadas** distribuidas en 13 clases de prueba con JUnit 5 y MockMvc, alcanzando un **100% de éxito (`0 fallos y 0 errores`)**, lo que asegura la estabilidad del software para su sustentación y puesta en marcha.
