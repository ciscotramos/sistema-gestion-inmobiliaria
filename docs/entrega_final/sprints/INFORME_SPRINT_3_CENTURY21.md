# FACULTAD DE INGENIERÍA
## PROGRAMA INGENIERÍA DE SISTEMAS E INFORMÁTICA

# SISTEMA WEB DE GESTIÓN INMOBILIARIA CENTURY 21
## INFORME DEL SPRINT 3

**Curso:** Curso Integrador II: Sistemas  
**Docente:** Mtro. Ing. César Cárdenas Latorre  
**Período del Sprint:** 22/09/2026 – 05/10/2026 (y estabilización E2E posterior)  

**Integrantes:**
- Gerson (`neyswollas@gmail.com`) — Scrum Master / Tech Lead Full-Stack
- `[PENDIENTE: Nombre y Apellidos del Integrante 2]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 3]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 4]`

**Versión:** 1.0  |  **Fecha:** 05 de octubre del 2026 (Estabilización E2E: noviembre 2026)

---

## HISTORIAL DE REVISIONES

| Fecha | Versión | Descripción | Autor |
| :--- | :---: | :--- | :--- |
| 04/10/2026 | 0.1 | Integración Full-Stack de Propiedades, Distritos y Características. | Equipo Scrum / Gerson |
| 05/10/2026 | 0.5 | Ajustes y depuración general del proyecto (commit cb4e3de). | Equipo Scrum / Gerson |
| 18/11/2026 | 1.0 | Integración E2E de Operaciones, Alquileres, Comisiones, CRM, ITIL y 157 tests. | Equipo Scrum / Gerson |

---

## 1. INTRODUCCIÓN

El presente informe corresponde al Sprint 3 (y fase de estabilización integral E2E) del Sistema Web de Gestión Inmobiliaria Century 21. En esta etapa culminante de desarrollo se ejecutó la integración Full-Stack de todos los módulos operativos de negocio, la ampliación del modelo de datos a 16 tablas y la validación integral del software.
El Sprint Goal comprendió: (1) integrar el catálogo de propiedades, imágenes, distritos y características (commit 92586bd); (2) completar los módulos comerciales transaccionales (Operaciones de Venta con bloqueo pesimista, Contratos de Alquiler y liquidación de Comisiones en USD/PEN); (3) conectar el módulo CRM (Clientes, Contactos, Seguimientos, Solicitudes de Visita) con control Anti-IDOR y patrón Read-Your-Own-Writes; (4) implementar los Dashboards diferenciados ADMIN y AGENTE; y (5) incorporar el módulo de Gestión de Incidentes ITIL (Unidad 4) alcanzando 157 pruebas de integración automatizadas con 0 fallos.

## 2. DOCUMENTACIÓN

### 2.1 PLANIFICACIÓN DEL SPRINT (HOJA DE CÁLCULO)

| ID | Historia de Usuario / Tarea Técnica | Responsable | Módulo / Archivos Clave | Estado |
| :--- | :--- | :--- | :--- | :--- |
| HU-13 | Integración Full-Stack de Propiedades, Galería, Distritos y Características. | Full-Stack | PropiedadController, UbicacionDistritoController, Propiedades.jsx | Completado |
| HU-14 | Operaciones de Venta (PESSIMISTIC_WRITE) y Contratos de Alquiler. | Developer Backend / Front | OperacionController, AlquilerController, Operaciones.jsx, Alquileres.jsx | Completado |
| HU-15 | Cálculo automático y liquidación de Comisiones (3% venta / 100% alquiler). | Tech Lead / Backend | ComisionController, Comisiones.jsx, ComisionesAgente.jsx | Completado |
| HU-16 | Módulos CRM (Clientes, Contactos, Seguimientos, Visitas) con Anti-IDOR. | Full-Stack | ClienteController, ContactoController, SolicitudVisitaController | Completado |
| HU-17 | Dashboards Gerencial (ADMIN) y Operativo (AGENTE) con ranking. | Full-Stack | DashboardController, Dashboard.jsx, DashboardAgente.jsx | Completado |
| HU-18 | Módulo de Incidentes ITIL (SLA P1-P4, INC-YYYY-XXXX) y corrección RBAC. | Tech Lead / QA | schema_tickets.sql, TicketController, Incidentes.jsx (useAuth) | Completado |
| HU-19 | Batería completa de 157 pruebas de integración y Dockerización Backend. | QA / Tech Lead | 13 clases *Tests.java (Surefire: 157/157), backend/Dockerfile | Completado |

> `[PENDIENTE — Insertar captura de Hoja de Cálculo (Sprint Backlog, Story Points y Burndown del Sprint 3)]`

### 2.2 PLANIFICACIÓN DEL MONDAY

El tablero de Monday.com reflejó el cierre progresivo de los módulos de negocio inmobiliario, CRM, Dashboards y el módulo de Incidentes ITIL de la Unidad 4, alcanzando la operatividad E2E evaluada en la Semana 18.

> `[PENDIENTE — Insertar captura del tablero Monday.com correspondiente al Sprint 3]`

## 3. DESARROLLO

### 3.1 FUNCIONAMIENTO

Durante el Sprint 3 y su fase de estabilización se integraron de extremo a extremo todas las capas del sistema, ampliando la base de datos a 16 tablas reales (13 de negocio en schema_v1.sql + 3 de soporte ITIL en schema_tickets.sql) con 180 registros semilla verificados mediante CHECKSUM TABLE entre Master y Réplica:
• Catálogo Inmobiliario, Operaciones y Comisiones: PropiedadController gestiona inmuebles y galería de imágenes; OperacionController y AlquilerController aplican bloqueo pesimista PESSIMISTIC_WRITE (findByIdWithLock) para evitar ventas o alquileres concurrentes; y ComisionController calcula automáticamente el 3% en ventas y 100% de una renta mensual en alquileres en USD y PEN.
• CRM, Dashboards y Módulo ITIL: ClienteService, ContactoService y SolicitudVisitaService aplican el patrón Read-Your-Own-Writes hacia el Master y aislamiento Anti-IDOR desde SecurityContextHolder. TicketController y Incidentes.jsx implementan gestión de incidentes ITIL con código único INC-YYYY-XXXX, prioridades P1-P4 (SLA 2h, 8h, 24h, 72h) y 5 estados.
• Alcance Parcial Documentado: Se documenta transparentemente que AdminController posee alta y listado (GET/POST) faltando PUT/DELETE, PerfilAgente lee los claims del JWT y Reportes.jsx utiliza datos estáticos MOCK_DATA.

![Figura 1 (Sprint 3). Diagrama de Casos de Uso UML Completo (22 Casos de Uso, ADMIN y AGENTE).](../diagramas/01_casos_de_uso_uml.png)

![Figura 2 (Sprint 3). Diagrama Entidad-Relación Completo de las 16 Tablas Reales en MySQL 8.0.](../diagramas/02_entidad_relacion.png)

#### 3.1.1 INTERFACES

Interfaces operativas integradas en el Sprint 3: Dashboards ADMIN y AGENTE, Propiedades, Operaciones, Alquileres, Comisiones/ComisionesAgente, Clientes, ContactosAgente, Visitas y el módulo ITIL completo (Incidentes.jsx, FormularioIncidente.jsx y DetalleTicket.jsx).

> `[PENDIENTE — Insertar capturas en vivo de Dashboards ADMIN/AGENTE, Propiedades, Operaciones/Comisiones y Módulo de Tickets ITIL]`

#### 3.1.2 PRUEBAS CON EL PRODUCT OWNER

| ID | Escenario Evaluado | Criterio / Evidencia Real | Estado |
| :---: | :--- | :--- | :---: |
| PO-S3-01 | Registro de Propiedad, imágenes, operación de Venta y generación automática de comisión (3%). | Estado de inmueble actualizado a Vendida y comisión generada en Comisiones. | Aprobado |
| PO-S3-02 | Aislamiento de datos entre asesores (Anti-IDOR) en Dashboards, Clientes y Comisiones. | Cada AGENTE visualiza exclusivamente sus métricas, cartera y comisiones. | Aprobado |
| PO-S3-03 | Registro y gestión de Ticket ITIL (INC-YYYY-XXXX) y validación de botones ADMIN vs AGENTE. | ADMIN edita/asigna/elimina tickets; AGENTE crea y consulta sus tickets vía useAuth(). | Aprobado |
| PO-S3-04 | Ejecución completa de la suite automatizada en Maven Surefire (13 clases de prueba). | 157 pruebas de integración y smoke ejecutadas: 0 fallos, 0 errores (BUILD SUCCESS). | Aprobado |

> `[PENDIENTE — Insertar captura de terminal con mvn test (157 tests BUILD SUCCESS) y acta/captura con Product Owner]`

### 3.2 GITLAB / GITHUB

#### 3.2.1 COMMITS

Commits registrados en Git durante el Sprint 3 (04/10/2026 al 05/10/2026) y estado del árbol de trabajo:

| N° | Hash | Fecha | Autor | Rama | Detalle y Alcance Real |
| :-: | :---: | :---: | :--- | :--- | :--- |
| 1 | 92586bd | 2026-10-04 | Gerson | develop | feat: integración de propiedades, distritos y características (51 archivos, +4,989 / -381 líneas, Dockerfile, data.sql y 3 suites de prueba). |
| 2 | cb4e3de | 2026-10-05 | Gerson | develop | chore: ajustes del proyecto (23 archivos, +21 / -75 líneas). |

**Nota de Repositorio:** *Los módulos implementados en la fase de estabilización posterior al 05/10/2026 (Operaciones, Alquileres, Comisiones, Clientes, Contactos, Visitas, Dashboards, Módulo ITIL schema_tickets.sql/TicketController y 8 clases de prueba adicionales hasta completar 157 tests) residen actualmente verificados en el árbol de trabajo local (git status). Se recomienda ejecutar 'git add' / 'git commit' / 'git push' antes de capturar el historial remoto en GitHub/GitLab.*

> `[PENDIENTE — Insertar captura de Commits del Sprint 3 en GitHub/GitLab tras subir los cambios de estabilización]`

#### 3.2.2 ISSUES

Incidencias críticas resueltas durante el Sprint 3 y auditoría técnica: (1) Corrección de reconocimiento de roles en front/src/admin/pages/Incidentes.jsx: leía localStorage.getItem('userInfo') provocando que esAdmin fuera siempre falso; se migró al Hook useAuth() leyendo 'usuario?.rol === ADMIN'; (2) Mitigación de latencia de replicación (Read-Your-Own-Writes) en ClienteService, ContactoService y SolicitudVisitaService; y (3) Prevención de dobles ventas concurrentes con bloqueo pesimista PESSIMISTIC_WRITE.

> `[PENDIENTE — Insertar captura de Issues y Pull Requests del Sprint 3 en GitHub/GitLab]`

## 4. CONCLUSIONES

- **1. Integración Full-Stack Completa y Auditada: **Se integraron las 3 capas del sistema cubriendo el 100% del flujo inmobiliario comercial, CRM, Dashboards por rol y mesa de ayuda ITIL sobre 16 tablas normalizadas en MySQL 8.0.
- **2. Calidad Verificada con 157 Pruebas de Integración: **Todas las reglas críticas (comisiones 3%/100%, bloqueo pesimista, seguridad JWT/RBAC, Anti-IDOR y ciclo de tickets ITIL) cuentan con cobertura automatizada con 0 fallos.
- **3. Corrección Controlada de Incidencias: **La resolución del bug de roles en Incidentes.jsx mediante useAuth() garantizó la separación exacta de privilegios entre ADMIN y AGENTE de cara a la sustentación final de la Semana 18.
