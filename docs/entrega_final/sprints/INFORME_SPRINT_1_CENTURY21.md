# FACULTAD DE INGENIERÍA
## PROGRAMA INGENIERÍA DE SISTEMAS E INFORMÁTICA

# SISTEMA WEB DE GESTIÓN INMOBILIARIA CENTURY 21
## INFORME DEL SPRINT 1

**Curso:** Curso Integrador II: Sistemas  
**Docente:** Mtro. Ing. César Cárdenas Latorre  
**Período del Sprint:** 14/08/2026 – 27/08/2026  

**Integrantes:**
- Gerson (`neyswollas@gmail.com`) — Scrum Master / Tech Lead Full-Stack
- `[PENDIENTE: Nombre y Apellidos del Integrante 2]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 3]`
- `[PENDIENTE: Nombre y Apellidos del Integrante 4]`

**Versión:** 1.0  |  **Fecha:** 27 de agosto del 2026

---

## HISTORIAL DE REVISIONES

| Fecha | Versión | Descripción | Autor |
| :--- | :---: | :--- | :--- |
| 14/08/2026 | 0.1 | Creación de repositorio Git e inicio del Sprint 1. | Equipo Scrum / Gerson |
| 24/08/2026 | 0.5 | Maquetación inicial del Frontend en React 18 + Vite. | Equipo Scrum / gerson-13 |
| 27/08/2026 | 1.0 | Documentación del Frontend y Merge del Pull Request #11. | Equipo Scrum / Gerson |

---

## 1. INTRODUCCIÓN

El presente informe detalla los avances planificados, desarrollados y validados durante el Sprint 1 del proyecto Sistema Web de Gestión Inmobiliaria Century 21, correspondiente al período del 14 al 27 de agosto del 2026 en el marco del Curso Integrador II: Sistemas.
El objetivo principal (Sprint Goal) del Sprint 1 fue estructurar el repositorio de control de versiones con flujo de ramas (main, develop y feature/maquetacion-frontend), inicializar el proyecto Frontend en React 18.2.0 + Vite 4.5.14 (declarado ^4.4.5 en package.json), y maquetar de manera integral tanto el portal público inmobiliario como la base visual del panel administrativo (Backoffice) para los roles ADMIN y AGENTE.

## 2. DOCUMENTACIÓN

### 2.1 PLANIFICACIÓN DEL SPRINT (HOJA DE CÁLCULO)

| ID | Historia de Usuario / Tarea Técnica | Responsable | Módulo / Archivos Clave | Estado |
| :--- | :--- | :--- | :--- | :--- |
| HU-01 | Configuración de repositorio Git, ramas e ignorado de artefactos. | Scrum Master / Tech Lead | README.md, .gitignore, ramas main/develop | Completado |
| HU-02 | Inicialización de SPA con React 18.2, React Router DOM 6.30.6 y Vite 4.5.14. | Developer Frontend | front/package.json, vite.config.js, App.jsx | Completado |
| HU-03 | Portal Público: Inicio, Catálogo con Filtros, Detalle, Nosotros y Contacto. | Developer Frontend | Home, Properties, PropertyDetail, About, Contact | Completado |
| HU-04 | Componentes UI reutilizables de portal y paginación. | Developer Frontend | Navbar, Footer, PropertyCard, Filters, Pagination | Completado |
| HU-05 | Maquetación del Backoffice y contexto inicial de autenticación. | Tech Lead / Frontend | AdminLayout, Sidebar, Dashboard, Propiedades, AuthContext | Completado |
| HU-06 | Documentación técnica del Frontend e integración mediante PR #11. | Equipo Scrum | front/README.md, Merge PR #11 hacia develop | Completado |

> `[PENDIENTE — Insertar captura de Hoja de Cálculo (Sprint Backlog, Story Points y Burndown del Sprint 1)]`

### 2.2 PLANIFICACIÓN DEL MONDAY

Las tarjetas de trabajo del Sprint 1 se organizaron en el tablero de Monday.com bajo los grupos de infraestructura Git, vistas públicas y maquetación del panel administrativo, verificando la transición de tareas hacia el estado Completado al cierre del 27/08/2026.

> `[PENDIENTE — Insertar captura del tablero Monday.com correspondiente al Sprint 1]`

## 3. DESARROLLO

### 3.1 FUNCIONAMIENTO

Durante el Sprint 1 se construyó una arquitectura Frontend SPA modular compuesta por 65 archivos y 14,932 líneas de código iniciales (commit 5cc82db), utilizando React 18.2.0, React Router DOM 6.30.6 y Vite 4.5.14.
Se implementaron dos áreas funcionales diferenciadas en la interfaz: (1) El portal público con catálogo interactivo, filtros multicriterio (Filters.jsx), tarjetas de inmueble (PropertyCard.jsx), paginación (Pagination.jsx), vista de detalle (PropertyDetail.jsx) y formulario de contacto; y (2) la estructura base del panel interno (AdminLayout.jsx, Sidebar.jsx, AdminHeader.jsx, Modal.jsx, ConfirmDialog.jsx, EmptyState.jsx, SearchBar.jsx y AdminPagination.jsx) junto con las vistas iniciales de Dashboard, Propiedades, Operaciones, Alquileres, Clientes, Comisiones, Usuarios y Reportes sobre datos mock iniciales (front/src/data/ y mockUsers.js).

#### 3.1.1 INTERFACES

Principales vistas implementadas en el Sprint 1: Home.jsx, Properties.jsx, PropertyDetail.jsx, About.jsx, Contact.jsx, Login.jsx, Dashboard.jsx, Propiedades.jsx, Clientes.jsx, Operaciones.jsx, Alquileres.jsx, Comisiones.jsx, Usuarios.jsx y Reportes.jsx.

> `[PENDIENTE — Insertar capturas de pantalla de las interfaces del Sprint 1 (Portal Público, Catálogo de Propiedades, Login y maquetación Admin)]`

#### 3.1.2 PRUEBAS CON EL PRODUCT OWNER

| ID | Escenario Evaluado | Criterio / Evidencia Real | Estado |
| :---: | :--- | :--- | :---: |
| PO-S1-01 | Navegación entre páginas públicas (Inicio, Propiedades, Nosotros, Contacto, Login). | Navegación SPA fluida mediante React Router sin recarga de página. | Aprobado |
| PO-S1-02 | Filtrado visual de propiedades por operación, tipo y ubicación en Properties.jsx. | Renderizado dinámico de tarjetas PropertyCard y paginación. | Aprobado |
| PO-S1-03 | Vista detalle del inmueble (PropertyDetail.jsx) con galería y ficha técnica. | Presentación clara de características, precio y formulario de consulta. | Aprobado |
| PO-S1-04 | Consistencia del panel administrativo (Sidebar, AdminHeader, tablas y modales). | Diseño uniforme Century 21 y usabilidad intuitiva para ADMIN/AGENTE. | Aprobado |

> `[PENDIENTE — Insertar captura o evidencia de revisión del Sprint 1 con el Product Owner]`

### 3.2 GITLAB / GITHUB

#### 3.2.1 COMMITS

Commits verificados en el historial Git del Sprint 1 (14/08/2026 al 27/08/2026):

| N° | Hash | Fecha | Autor | Rama | Detalle y Alcance Real |
| :-: | :---: | :---: | :--- | :--- | :--- |
| 1 | cfe68e7 | 2026-08-14 | Gerson350 | main | Initial commit (README.md, +2 líneas). |
| 2 | d8347cf | 2026-08-17 | Gerson350 | main | Create .gitignore (+1 línea). |
| 3 | 5cc82db | 2026-08-24 | gerson-13 | feature/maquetacion-frontend | feat: desarrollo inicial del front-end (65 archivos, +14,932 líneas). |
| 4 | 7275e35 | 2026-08-27 | gerson-13 | feature/maquetacion-frontend | docs: documentar maquetacion front-end (front/README.md, +3 líneas). |
| 5 | 1182a30 | 2026-08-27 | Gerson350 | develop | Merge pull request #11 from gerson-13/feature/maquetacion-frontend. |

> `[PENDIENTE — Insertar captura de la lista de commits del Sprint 1 en GitHub/GitLab]`

#### 3.2.2 ISSUES

Durante el Sprint 1 se gestionó la rama funcional feature/maquetacion-frontend, culminando con la revisión e integración mediante el Pull Request #11 (commit 1182a30 el 27/08/2026) hacia la rama de integración develop, dejando documentada la estructura del Frontend en front/README.md.

> `[PENDIENTE — Insertar captura del Pull Request #11 e Issues del Sprint 1 en GitHub/GitLab]`

## 4. CONCLUSIONES

- **1. Base Visual y Navegación Consolidada: **Se completó la maquetación integral del portal público y del panel Backoffice en React 18.2 + Vite 4.5.14, estableciendo componentes reutilizables y una guía de estilos consistente.
- **2. Flujo de Trabajo Colaborativo en Git: **Se instauró la estrategia de ramificación (main, develop y feature/maquetacion-frontend) validada con la integración exitosa del Pull Request #11.
- **3. Preparación para Integración con Backend: **La separación en servicios Frontend (front/src/admin/services/) sobre estructuras de datos definidas permitió preparar el terreno para la conexión con la API REST en los Sprints siguientes.
