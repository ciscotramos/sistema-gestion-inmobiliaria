# DOCUMENTACIÓN TÉCNICA DE DIAGRAMAS — INFORME FINAL SEMANA 18
## Sistema Web de Gestión Inmobiliaria Century 21
### Curso Integrador II: Sistemas | UTP | Mtro. Ing. César Cárdenas Latorre

---

## ÍNDICE DE DIAGRAMAS GENERADOS

| N° | Diagrama | Formato PNG (Reporte) | Formato Editable (Vector / Código) | Visor Web Local |
|:---:|---|---|---|---|
| **1** | **Diagrama de Casos de Uso UML** | [01_casos_de_uso_uml.png](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/01_casos_de_uso_uml.png) | [01_casos_de_uso_uml.svg](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/01_casos_de_uso_uml.svg)<br/>[01_casos_de_uso_uml.mmd](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/01_casos_de_uso_uml.mmd) | [01_casos_de_uso_uml.html](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/01_casos_de_uso_uml.html) |
| **2** | **Diagrama Entidad-Relación (DER)** | [02_entidad_relacion.png](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/02_entidad_relacion.png) | [02_entidad_relacion.svg](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/02_entidad_relacion.svg)<br/>[02_entidad_relacion.mmd](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/02_entidad_relacion.mmd) | [02_entidad_relacion.html](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/02_entidad_relacion.html) |
| **3** | **Diagrama de Arquitectura de Software** | [03_arquitectura_software.png](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/03_arquitectura_software.png) | [03_arquitectura_software.svg](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/03_arquitectura_software.svg)<br/>[03_arquitectura_software.mmd](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/03_arquitectura_software.mmd) | [03_arquitectura_software.html](file:///home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas/03_arquitectura_software.html) |

---

## 1. DIAGRAMA DE CASOS DE USO UML (Apartado 2.2.2 del Informe Final)

### 1.1 Actores del Sistema
1. **Administrador (`ADMIN`)**: Posee privilegios globales sobre la plataforma. Es responsable de la creación de personal operativo, configuración de catálogos maestros, liquidación y pago de comisiones, visualización analítica del negocio y gobernanza de incidentes ITIL.
2. **Asesor Inmobiliario (`AGENTE`)**: Actor operativo enfocado en la intermediación inmobiliaria. Gestiona las propiedades a su cargo, atiende prospectos asignados, conduce solicitudes de visita, registra operaciones de venta/alquiler y reporta incidencias técnicas.

### 1.2 Catálogo de Casos de Uso por Módulo Funcional

#### Módulo 1: Seguridad, Autenticación y Perfil
*   **CU01: Iniciar Sesión (JWT / BCrypt)** *(Ambos)*: Punto de entrada único. Valida credenciales contra MySQL (hash BCrypt) y emite un token JWT con tiempo de expiración de 24 horas y claims de rol. Mapeado a `AuthController.java` (`POST /api/auth/login`).
*   **CU02: Consultar Perfil Propio** *(Ambos)*: Permite al usuario autenticado consultar sus datos de identidad y cargo mediante `AgenteController.java` (`GET /api/agente/perfil`).
*   **CU03: Gestionar Asesores Inmobiliarios** *(ADMIN)*: Registro de nuevos agentes encriptando contraseñas con `PasswordEncoder` y consulta del padrón de usuarios (`AdminController.java`).

#### Módulo 2: Catálogo Inmobiliario
*   **CU04: Consultar Catálogo con Filtros Avanzados** *(Ambos)*: Búsqueda facetada por distrito, rango de precios, tipo de inmueble y modalidad (`PropiedadController.java`).
*   **CU05: Registrar Nueva Propiedad** *(Ambos)*: Alta de inmuebles con especificaciones de metraje, habitaciones y ubicación.
*   **CU06: Actualizar Propiedad y Estados** *(Ambos)*: Transición de ciclo de vida del inmueble (Disponible, Reservada, Vendida, Alquilada).
*   **CU07: Gestionar Galería de Imágenes** *(Ambos)*: Carga, ordenamiento y designación de fotografía de portada (`PropiedadController.java`).
*   **CU08: Administrar Distritos y Amenidades** *(ADMIN)*: Mantenimiento de tablas maestras normalizadas (`UbicacionDistritoController.java`, `CaracteristicaController.java`).

#### Módulo 3: Operaciones Comerciales y Comisiones
*   **CU09: Registrar Operación de Venta** *(Ambos)*: Cierre comercial con **bloqueo pesimista** (`PESSIMISTIC_WRITE`) para evitar dobles ventas concurrentes (`OperacionController.java`).
*   **CU10: Registrar Contrato de Alquiler** *(Ambos)*: Formalización de contratos de arrendamiento con registro de fianza y mensualidad (`AlquilerController.java`).
*   **CU11: Visualizar Dashboard Global y Ranking** *(ADMIN)*: Panel analítico consolidado con métricas de facturación, inventario y productividad (`DashboardController.java`).
*   **CU12: Consultar Dashboard Personal de Asesor** *(AGENTE)*: Panel individual con metas del mes, comisiones proyectadas y agenda operativa.
*   **CU13: Liquidar y Resumir Comisiones Globales** *(ADMIN)*: Aprobación, pago o cancelación de comisiones según política Century 21 (3% venta, 100% primer mes alquiler) en `ComisionController.java`.
*   **CU14: Consultar Comisiones Personales** *(AGENTE)*: Historial de liquidaciones devengadas por el asesor autenticado.

#### Módulo 4: CRM, Contactos y Visitas
*   **CU15: Gestionar Clientes y Leads** *(Ambos)*: Directorio de prospectos. Aplica control **Anti-IDOR**: el asesor solo visualiza los clientes asignados bajo su custodia.
*   **CU16: Registrar Seguimiento de Contactos** *(Ambos)*: Bitácora cronológica de llamadas, mensajes y notas sobre un prospecto (`ContactoController.java`).
*   **CU17: Asignar Contactos a Asesores** *(ADMIN)*: Distribución equitativa de leads captados desde la web pública.
*   **CU18: Gestionar Solicitudes de Visita** *(Ambos)*: Coordinación de citas presenciales en franjas mañana/tarde (`SolicitudVisitaController.java`).

#### Módulo 5: Gestión de Incidentes (ITIL)
*   **CU19: Reportar Ticket de Incidencia (SLA)** *(Ambos)*: Creación de ticket con código estandarizado `INC-YYYY-XXXX`, clasificación P1–P4 y cálculo de SLA en horas.
*   **CU20: Consultar Mis Tickets Reportados** *(AGENTE)*: Vista filtrada de tickets levantados por el agente en sesión.
*   **CU21: Administrar y Asignar Tickets ITIL** *(ADMIN)*: Asignación de técnico, transición de estados (Nuevo → En Proceso → Resuelto → Cerrado) y registro de resolución.
*   **CU22: Eliminar Ticket de Incidencia** *(ADMIN)*: Purga administrativa de tickets erróneos o duplicados.

---

## 2. DIAGRAMA ENTIDAD-RELACIÓN — DER (Apartado 2.2.3 del Informe Final)

El modelo de persistencia está conformado por **16 tablas normalizadas** (Tercera Forma Normal - 3NF), alojadas en MySQL 8.0:

```
                                  [ubicaciones_distritos]
                                             │
                                             │ 1:N (distrito_id)
                                             ▼
[usuarios] ────────── 1:N (agente_id) ──▶ [propiedades] ◀── 1:N ── [propiedad_imagenes]
    │                                        │       │
    │ 1:N (agente_id)                         │       │ N:M puente
    ├─────────────────────────────────────────┤       ▼
    │                                         │   [propiedad_caracteristicas]
    ▼                                         ▼               ▲
[clientes] ◀────── 1:N (cliente_id) ──── [operaciones]         │ 1:N
    │                                         │        [caracteristicas]
    │ 1:N                                     │ 1:1
    ▼                                         ▼
[contactos] ── 1:N ── [seguimientos]     [comisiones] ◀── 1:1 ── [alquileres]
    │                                         ▲                       ▲
    │ 1:N (cliente_id)                        │ 1:N (agente_id)        │ 1:N
    ▼                                         │                       │
[solicitudes_visita] ─────────────────────────┴───────────────────────┘

[prioridades] ── 1:N ──▶ [tickets] ◀── 1:N ── [estados_ticket]
                           ▲   ▲
        1:N (reporta) ─────┤   ├───── 1:N (asignado)
                           [usuarios]
```

### 2.1 Diccionario de Tablas y Cardinalidades

| Tabla | Clave Primaria (PK) | Claves Foráneas (FK) | Cardinalidades Relacionadas | Propósito de Negocio |
|---|---|---|---|---|
| `usuarios` | `id` (BIGINT) | — | 1:N con propiedades, clientes, contactos, operaciones, comisiones, tickets | Repositorio de identidades (ADMIN, AGENTE) con contraseñas BCrypt. |
| `ubicaciones_distritos` | `id` (BIGINT) | — | 1:N con propiedades | Normalización geográfica para filtrado de inmuebles en Lima. |
| `caracteristicas` | `id` (BIGINT) | — | 1:N con propiedad_caracteristicas | Catálogo maestro de amenidades (Piscina, Ascensor, Cochera). |
| `propiedades` | `id` (BIGINT) | `distrito_id` → ubicaciones_distritos<br>`agente_id` → usuarios | 1:N con imágenes, operaciones, alquileres, visitas, contactos | Entidad núcleo del portafolio inmobiliario en venta y alquiler. |
| `propiedad_imagenes` | `id` (BIGINT) | `propiedad_id` → propiedades | N:1 con propiedades | Galería multimedia con control de orden y fotografía de portada. |
| `propiedad_caracteristicas` | `propiedad_id`, `caracteristica_id` | `propiedad_id` → propiedades<br>`caracteristica_id` → caracteristicas | N:M entre propiedades y características | Tabla asociativa que implementa la relación muchos a muchos. |
| `clientes` | `id` (BIGINT) | `agente_id` → usuarios<br>`propiedad_interes_id` → propiedades | 1:N con contactos, solicitudes_visita, operaciones, alquileres | Registro de prospectos, compradores, vendedores e inquilinos. |
| `contactos` | `id` (BIGINT) | `cliente_id` → clientes<br>`propiedad_id` → propiedades<br>`agente_id` → usuarios | 1:N con seguimientos_contacto | Consultas recibidas por canales digitales (Web, WhatsApp). |
| `seguimientos_contacto` | `id` (BIGINT) | `contacto_id` → contactos<br>`agente_id` → usuarios | N:1 con contactos | Bitácora de interacciones comerciales realizadas por el asesor. |
| `solicitudes_visita` | `id` (BIGINT) | `cliente_id` → clientes<br>`propiedad_id` → propiedades<br>`agente_id` → usuarios | N:1 con cliente, propiedad y asesor | Agenda de citas presenciales con franjas horarias segregadas. |
| `operaciones` | `id` (BIGINT) | `cliente_id` → clientes<br>`propiedad_id` → propiedades<br>`agente_id` → usuarios | 1:1 con comisiones | Cierre de compraventa con persistencia transaccional. |
| `alquileres` | `id` (BIGINT) | `cliente_id` → clientes<br>`propiedad_id` → propiedades | 1:1 con comisiones | Contratos de arrendamiento inmobiliario y depósito de garantía. |
| `comisiones` | `id` (BIGINT) | `operacion_id` → operaciones<br>`alquiler_id` → alquileres<br>`agente_id` → usuarios | N:1 con usuarios; 1:1 condicional con operación o alquiler | Registro financiero de honorarios (3% venta, 1 mes alquiler). |
| `prioridades` | `id` (INT) | — | 1:N con tickets | Niveles de criticidad ITIL con SLA (P1: 2h, P2: 8h, P3: 24h, P4: 72h). |
| `estados_ticket` | `id` (INT) | — | 1:N con tickets | Estados del ciclo de vida ITIL (Nuevo, En Proceso, Resuelto, etc.). |
| `tickets` | `id` (BIGINT) | `prioridad_id` → prioridades<br>`estado_id` → estados_ticket<br>`usuario_reporta_id` → usuarios<br>`usuario_asignado_id` → usuarios | N:1 con prioridades, estados y usuarios | Gestión técnica de incidentes con código único `INC-YYYY-XXXX`. |

---

## 3. DIAGRAMA DE ARQUITECTURA DE SOFTWARE (Apartado 2.2.1 del Informe Final)

La solución adopta un patrón **Monolito Modular Desacoplado** con segregación estricta de responsabilidades entre cliente, servicio backend y clúster de base de datos.

### 3.1 Flujo Integral de Ejecución y Read/Write Splitting

```
[ FRONTEND React 18 / Vite ]
            │
            │ HTTP/1.1 REST + Bearer <JWT>
            ▼
[ SPRING BOOT 3.3.4 (Tomcat 8080) ]
            │
            ├─▶ JwtAuthenticationFilter ──▶ SecurityContextHolder (Roles RBAC)
            ├─▶ REST Controllers (15) ────▶ GlobalExceptionHandler (@ControllerAdvice)
            └─▶ Services Transaccionales (12)
                      │
                      ▼
         [ Spring Data JPA / Hibernate ]
                      │
                      ▼
       [ LazyConnectionDataSourceProxy ]
                      │  (Difiere adquisición de conexión JDBC)
                      ▼
             [ RoutingDataSource ]
           ¿Es transacción readOnly?
                 │            │
      readOnly = false   readOnly = true
       (INSERT/UPDATE/DELETE)   (SELECT)
                 │            │
                 ▼            ▼
          [Pool Master]   [Pool Replica]
          (HikariCP)      (HikariCP)
                 │            │
       JDBC 3306 │            │ JDBC 3307
                 ▼            ▼
         ┌──────────────┐   ┌──────────────┐
         │ MySQL Master │   │ MySQL Replica│
         │  (Puerto 3306)│   │  (Puerto 3307)│
         └──────┬───────┘   └──────▲───────┘
                │ Binary Log       │ Relay Log / SQL Thread
                └──────────────────┘
                 Replicación Asíncrona (Seconds_Behind_Source: 0)
```

### 3.2 Mecanismos Clave de Escalabilidad y Confiabilidad

1. **LazyConnectionDataSourceProxy**: Hibernate tradicionalmente solicita una conexión física JDBC al abrir una transacción `@Transactional`. El proxy intermedio intercepta la llamada y pospone la conexión real hasta que se ejecuta la primera sentencia SQL, garantizando que el `RoutingDataSource` conozca con certeza el flag `readOnly` antes de seleccionar el pool.
2. **RoutingDataSource (Read/Write Splitting)**:
   - Si `isCurrentTransactionReadOnly() == true`: Selecciona el pool de la **Réplica MySQL (puerto 3307)**. Todas las consultas de lectura pesada (catálogo, dashboard, listados) no consumen recursos del Master.
   - Si `isCurrentTransactionReadOnly() == false`: Selecciona el pool del **Master MySQL (puerto 3306)**. Garantiza que todas las transacciones ACID críticas (ventas, contratos, altas de tickets) se escriban exclusivamente en el nodo primario.
3. **Replicación Asíncrona Master-Replica**:
   - Master (`server_id = 1`, `read_only = 0`): Genera Binary Logs continuos (`mysql-bin.00000X`).
   - Replica (`server_id = 2`, `read_only = 1`, `super_read_only = 1`): Su hilo `I/O Thread` recibe los eventos y los escribe en Relay Logs locales; su hilo `SQL Thread` ejecuta las sentencias. Monitoreado con `Seconds_Behind_Source = 0`.
4. **Concurrencia Segura mediante Locking Pesimista**:
   - En `OperacionRepository` y `AlquilerRepository`, la consulta de verificación de disponibilidad del inmueble se ejecuta mediante `findByIdWithLock` con `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`), bloqueando la fila a nivel de base de datos para impedir condiciones de carrera (Race Conditions) en operaciones simultáneas sobre la misma propiedad.
5. **Control de Acceso y Defensa Anti-IDOR**:
   - Spring Security valida el JWT mediante `JwtAuthenticationFilter`. En cada invocación a endpoints sensibles (ej. mis comisiones, mis clientes), la capa de servicio extrae la identidad del agente directamente de `SecurityContextHolder.getContext().getAuthentication().getName()`, impidiendo que un asesor manipule parámetros de URL para acceder a información de otros agentes.

---

## 4. INSTRUCCIONES DE USO PARA EL INFORME FINAL (SEMANA 18)

1. **Inserción de Imágenes en el Documento Word (`TEMPLATE - INFORME FINAL.docx`)**:
   - Sección **2.2.1 Arquitectura de Software**: Insertar `03_arquitectura_software.png` (ancho sugerido: 15–16 cm).
   - Sección **2.2.2 Diagrama de Casos de Uso**: Insertar `01_casos_de_uso_uml.png` (en orientación horizontal o tamaño ajustado).
   - Sección **2.2.3 Diagrama de Base de Datos**: Insertar `02_entidad_relacion.png` (ancho sugerido: 16 cm).
2. **Edición o Ajustes Vectoriales Posteriores**:
   - Los archivos `.svg` pueden abrirse y modificarse directamente en cualquier editor vectorial (Inkscape, Adobe Illustrator, draw.io o Figma) sin pérdida de calidad.
   - Los archivos `.mmd` contienen el código fuente en texto plano para importarse o editarse en [Mermaid Live Editor](https://mermaid.live).
3. **Apertura de Visores Interactivos**:
   - Puedes abrir directamente cualquiera de los archivos `.html` en tu navegador (`brave-browser 01_casos_de_uso_uml.html`) para visualizar los diagramas a pantalla completa con zoom dinámico.
