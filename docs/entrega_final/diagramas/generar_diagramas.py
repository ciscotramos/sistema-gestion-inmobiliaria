#!/usr/bin/env python3
"""
generar_diagramas.py
Generador automático de diagramas técnicos para el Informe Final UTP (Semana 18).
Produce:
  - 01_casos_de_uso_uml (.mmd, .html, .svg, .png)
  - 02_entidad_relacion (.mmd, .html, .svg, .png)
  - 03_arquitectura_software (.mmd, .html, .svg, .png)
"""

import os
import re
import subprocess
from PIL import Image

OUT_DIR = "/home/gerson/Documentos/sistema-gestion-inmobiliaria/docs/entrega_final/diagramas"
os.makedirs(OUT_DIR, exist_ok=True)

# ==============================================================================
# 1. DIAGRAMA DE CASOS DE USO UML
# ==============================================================================
CU_MMD = """flowchart LR
    classDef actorAdmin fill:#1e293b,stroke:#dc2626,stroke-width:2.5px,color:#ffffff,font-weight:bold,font-size:14px;
    classDef actorAgente fill:#1e293b,stroke:#16a34a,stroke-width:2.5px,color:#ffffff,font-weight:bold,font-size:14px;
    classDef adminCase fill:#fef2f2,stroke:#ef4444,stroke-width:1.5px,color:#991b1b,font-size:12px;
    classDef agenteCase fill:#f0fdf4,stroke:#22c55e,stroke-width:1.5px,color:#166534,font-size:12px;
    classDef sharedCase fill:#eff6ff,stroke:#3b82f6,stroke-width:1.5px,color:#1e3a8a,font-size:12px;

    admin["👤 Administrador<br/>(ADMIN)"]:::actorAdmin
    agente["👤 Asesor Inmobiliario<br/>(AGENTE)"]:::actorAgente

    subgraph Sistema ["<b>SISTEMA WEB DE GESTIÓN INMOBILIARIA CENTURY 21</b>"]
        direction TB

        subgraph ModSeg ["Módulo 1: Seguridad, Autenticación y Perfil"]
            CU01(["CU01: Iniciar Sesión (JWT / BCrypt)"]):::sharedCase
            CU02(["CU02: Consultar Perfil Propio"]):::sharedCase
            CU03(["CU03: Gestionar Asesores Inmobiliarios"]):::adminCase
        end

        subgraph ModInm ["Módulo 2: Catálogo Inmobiliario"]
            CU04(["CU04: Consultar Catálogo con Filtros"]):::sharedCase
            CU05(["CU05: Registrar Nueva Propiedad"]):::sharedCase
            CU06(["CU06: Actualizar Propiedad y Estados"]):::sharedCase
            CU07(["CU07: Gestionar Galería de Imágenes"]):::sharedCase
            CU08(["CU08: Administrar Distritos y Amenidades"]):::adminCase
        end

        subgraph ModCom ["Módulo 3: Operaciones Comerciales y Comisiones"]
            CU09(["CU09: Registrar Operación de Venta (Locking)"]):::sharedCase
            CU10(["CU10: Registrar Contrato de Alquiler"]):::sharedCase
            CU11(["CU11: Dashboard Global y Ranking Asesores"]):::adminCase
            CU12(["CU12: Dashboard Personal de Asesor"]):::agenteCase
            CU13(["CU13: Liquidar y Resumir Comisiones Globales"]):::adminCase
            CU14(["CU14: Consultar Comisiones Personales"]):::agenteCase
        end

        subgraph ModCRM ["Módulo 4: CRM, Contactos y Visitas"]
            CU15(["CU15: Gestionar Clientes y Leads (Anti-IDOR)"]):::sharedCase
            CU16(["CU16: Registrar Seguimiento de Contactos"]):::sharedCase
            CU17(["CU17: Asignar Contactos a Asesores"]):::adminCase
            CU18(["CU18: Gestionar Solicitudes de Visita"]):::sharedCase
        end

        subgraph ModITIL ["Módulo 5: Gestión de Incidentes (ITIL)"]
            CU19(["CU19: Reportar Ticket de Incidencia (SLA)"]):::sharedCase
            CU20(["CU20: Consultar Mis Tickets Reportados"]):::agenteCase
            CU21(["CU21: Administrar y Asignar Tickets ITIL"]):::adminCase
            CU22(["CU22: Eliminar Ticket de Incidencia"]):::adminCase
        end
    end

    %% Relaciones de uso - ADMINISTRADOR
    admin --- CU01
    admin --- CU02
    admin --- CU03
    admin --- CU04
    admin --- CU05
    admin --- CU06
    admin --- CU07
    admin --- CU08
    admin --- CU09
    admin --- CU10
    admin --- CU11
    admin --- CU13
    admin --- CU15
    admin --- CU16
    admin --- CU17
    admin --- CU18
    admin --- CU19
    admin --- CU21
    admin --- CU22

    %% Relaciones de uso - ASESOR INMOBILIARIO (AGENTE)
    agente --- CU01
    agente --- CU02
    agente --- CU04
    agente --- CU05
    agente --- CU06
    agente --- CU07
    agente --- CU09
    agente --- CU10
    agente --- CU12
    agente --- CU14
    agente --- CU15
    agente --- CU16
    agente --- CU18
    agente --- CU19
    agente --- CU20
"""

# ==============================================================================
# 2. DIAGRAMA ENTIDAD-RELACIÓN (16 TABLAS REALES)
# ==============================================================================
ER_MMD = """erDiagram
    usuarios ||--o{ propiedades : "agente_id"
    usuarios ||--o{ clientes : "agente_id"
    usuarios ||--o{ contactos : "agente_id"
    usuarios ||--o{ seguimientos_contacto : "agente_id"
    usuarios ||--o{ solicitudes_visita : "agente_id"
    usuarios ||--o{ operaciones : "agente_id"
    usuarios ||--o{ comisiones : "agente_id"
    usuarios ||--o{ tickets : "usuario_reporta_id"
    usuarios ||--o{ tickets : "usuario_asignado_id"

    ubicaciones_distritos ||--o{ propiedades : "distrito_id"

    propiedades ||--o{ propiedad_imagenes : "propiedad_id"
    propiedades ||--o{ propiedad_caracteristicas : "propiedad_id"
    caracteristicas ||--o{ propiedad_caracteristicas : "caracteristica_id"

    propiedades ||--o{ clientes : "propiedad_interes_id"
    propiedades ||--o{ contactos : "propiedad_id"
    propiedades ||--o{ solicitudes_visita : "propiedad_id"
    propiedades ||--o{ operaciones : "propiedad_id"
    propiedades ||--o{ alquileres : "propiedad_id"

    clientes ||--o{ contactos : "cliente_id"
    contactos ||--o{ seguimientos_contacto : "contacto_id"
    clientes ||--o{ solicitudes_visita : "cliente_id"
    clientes ||--o{ operaciones : "cliente_id"
    clientes ||--o{ alquileres : "cliente_id"

    operaciones ||--o| comisiones : "operacion_id"
    alquileres ||--o| comisiones : "alquiler_id"

    prioridades ||--o{ tickets : "prioridad_id"
    estados_ticket ||--o{ tickets : "estado_id"

    usuarios {
        bigint id PK
        varchar nombre
        varchar email UK
        varchar password_hash
        varchar rol
        varchar telefono
        varchar cargo
        boolean activo
        timestamp creado_en
    }

    ubicaciones_distritos {
        bigint id PK
        varchar nombre
        varchar provincia
        varchar departamento
    }

    caracteristicas {
        bigint id PK
        varchar nombre
        varchar categoria
    }

    propiedades {
        bigint id PK
        bigint distrito_id FK
        bigint agente_id FK
        varchar titulo
        varchar operacion
        varchar tipo
        decimal precio
        varchar moneda
        varchar direccion
        int habitaciones
        int banios
        decimal area_total
        varchar estado
        timestamp creado_en
    }

    propiedad_imagenes {
        bigint id PK
        bigint propiedad_id FK
        varchar url
        int orden
        boolean es_principal
        timestamp creado_en
    }

    propiedad_caracteristicas {
        bigint propiedad_id PK,FK
        bigint caracteristica_id PK,FK
    }

    clientes {
        bigint id PK
        bigint agente_id FK
        bigint propiedad_interes_id FK
        varchar nombre
        varchar apellido
        varchar email
        varchar telefono
        varchar tipo
        varchar estado
        timestamp creado_en
    }

    contactos {
        bigint id PK
        bigint cliente_id FK
        bigint propiedad_id FK
        bigint agente_id FK
        varchar tipo
        text mensaje
        varchar canal
        varchar estado
        timestamp creado_en
    }

    seguimientos_contacto {
        bigint id PK
        bigint contacto_id FK
        bigint agente_id FK
        text nota
        timestamp creado_en
    }

    solicitudes_visita {
        bigint id PK
        bigint cliente_id FK
        bigint propiedad_id FK
        bigint agente_id FK
        date fecha_preferida
        varchar franja_horaria
        varchar estado
        timestamp creado_en
    }

    operaciones {
        bigint id PK
        bigint cliente_id FK
        bigint propiedad_id FK
        bigint agente_id FK
        varchar tipo
        decimal monto
        varchar moneda
        date fecha_operacion
        varchar estado
        timestamp creado_en
    }

    alquileres {
        bigint id PK
        bigint cliente_id FK
        bigint propiedad_id FK
        date fecha_inicio
        date fecha_fin
        decimal monto_mensual
        varchar moneda
        decimal deposito_garantia
        varchar estado
        timestamp creado_en
    }

    comisiones {
        bigint id PK
        bigint operacion_id FK
        bigint alquiler_id FK
        bigint agente_id FK
        varchar tipo_operacion
        decimal monto_base
        decimal porcentaje
        decimal monto_comision
        varchar moneda
        varchar estado
        date fecha_pago
        timestamp creado_en
    }

    prioridades {
        int id PK
        varchar nombre
        varchar descripcion
        int sla_horas
        varchar color_hex
    }

    estados_ticket {
        int id PK
        varchar nombre
        varchar descripcion
        boolean es_terminal
        int orden
    }

    tickets {
        bigint id PK
        varchar codigo UK
        varchar titulo
        text descripcion
        varchar modulo_afectado
        int prioridad_id FK
        int estado_id FK
        bigint usuario_reporta_id FK
        bigint usuario_asignado_id FK
        text resolucion
        timestamp fecha_resolucion
        timestamp creado_en
    }
"""

# ==============================================================================
# 3. DIAGRAMA DE ARQUITECTURA DE SOFTWARE
# ==============================================================================
ARCH_MMD = """flowchart TB
    classDef client fill:#f0f9ff,stroke:#0284c7,stroke-width:2px,color:#0c4a6e;
    classDef react fill:#e0f2fe,stroke:#0369a1,stroke-width:1.5px,color:#075985;
    classDef security fill:#fef3c7,stroke:#d97706,stroke-width:1.5px,color:#78350f;
    classDef spring fill:#f1f5f9,stroke:#64748b,stroke-width:1.5px,color:#1e293b;
    classDef routing fill:#fdf4ff,stroke:#c026d3,stroke-width:1.5px,color:#701a75;
    classDef master fill:#fef2f2,stroke:#dc2626,stroke-width:2px,color:#7f1d1d;
    classDef replica fill:#ecfdf5,stroke:#059669,stroke-width:2px,color:#064e3b;
    classDef docker fill:#eef2ff,stroke:#4f46e5,stroke-width:1.5px,color:#312e81;

    subgraph CLIENTE ["🌐 CAPA PRESENTACIÓN — FRONTEND (Vite Dev Server / Navegador Web)"]
        direction TB
        subgraph SPA ["React 18.2 + Vite 4.5.14 (Puerto 5173)"]
            direction LR
            router["React Router v6<br/>(Enrutador SPA)"]:::react
            guard["RequireRole<br/>(Guardián RBAC)"]:::react
            authContext["AuthContext<br/>(JWT sesion_actual)"]:::react
            views["Vistas Modulares (React.lazy)<br/>Dashboard / Propiedades / CRM / ITIL"]:::react
            apiClient["apiClient.js (Axios)<br/>Interceptor Bearer JWT & 401 Redirect"]:::react

            router --> guard --> views
            views --> authContext
            views --> apiClient
        end
    end

    apiClient ==>|"Protocolo HTTP/1.1 REST (JSON)<br/>Cabecera: Authorization: Bearer &lt;JWT&gt;<br/>CORS Permitido: localhost:5173"| BACKEND

    subgraph BACKEND ["⚙️ CAPA APLICACIÓN — BACKEND (Spring Boot 3.3.4 + OpenJDK 21 LTS - Puerto 8080)"]
        direction TB

        subgraph SEC ["Seguridad y Autenticación (Spring Security 6)"]
            direction LR
            jwtFilter["JwtAuthenticationFilter<br/>(Extracción Bearer)"]:::security
            jwtService["JwtService<br/>(HMAC-SHA256 / 24h)"]:::security
            secCtx["SecurityContextHolder<br/>(ROLE_ADMIN / ROLE_AGENTE)"]:::security
            errHandler["GlobalExceptionHandler<br/>(@RestControllerAdvice)"]:::security

            jwtFilter --> jwtService --> secCtx
        end

        subgraph REST ["Controladores REST API (15 Controllers)"]
            direction LR
            c1["AdminController<br/>PropiedadController<br/>OperacionController"]:::spring
            c2["ClienteController<br/>ContactoController<br/>SolicitudVisitaController"]:::spring
            c3["TicketController (ITIL)<br/>ComisionController<br/>DashboardController"]:::spring
        end

        subgraph SERVICE ["Capa de Servicios Transaccionales (12 Services)"]
            direction TB
            srvLogic["Lógica de Negocio & Validaciones Jakarta (@Valid)<br/>Control Anti-IDOR: Resolución de identidad desde SecurityContext"]:::spring
            srvTx["Gestión Transaccional y Concurrencia<br/>• @Transactional (Operaciones de Escritura / Master)<br/>• @Transactional(readOnly = true) (Operaciones de Lectura / Replica)<br/>• Concurrencia: Bloqueo Pesimista (findByIdWithLock / PESSIMISTIC_WRITE)"]:::spring
            srvLogic --> srvTx
        end

        subgraph ROUTING ["Enrutamiento Dinámico de Datos (Read/Write Splitting)"]
            direction TB
            jpaRepo["Spring Data JPA Repositories (15 Repositorios)"]:::spring
            lazyProxy["LazyConnectionDataSourceProxy<br/>(Difiere asignación física de conexión JDBC hasta consulta SQL)"]:::routing
            routingDS{"RoutingDataSource (AbstractRoutingDataSource)<br/>¿TransactionSynchronizationManager.isCurrentTransactionReadOnly()?"}:::routing
            poolMaster[("HikariCP Pool — Master<br/>(Conexiones de Escritura)")]:::master
            poolReplica[("HikariCP Pool — Replica<br/>(Conexiones de Lectura)")]:::replica

            jpaRepo --> lazyProxy --> routingDS
            routingDS -->|"readOnly = false<br/>(INSERT, UPDATE, DELETE)"| poolMaster
            routingDS -->|"readOnly = true<br/>(SELECT)"| poolReplica
        end

        SEC --> REST
        REST --> SERVICE
        SERVICE --> ROUTING
    end

    subgraph DOCKER ["🐳 CAPA PERSISTENCIA — DOCKER ENGINE 29.7.2 (Linux Mint 22.3)"]
        direction LR

        subgraph D_MASTER ["MySQL 8.0 Master (Contenedor 'inmobiliaria_db')"]
            direction TB
            dbMaster[("<b>MySQL 8 Master</b><br/>Puerto: 3306<br/>read_only = 0 (RW)<br/>server_id = 1")]:::master
            binlog[("Binary Log<br/>mysql-bin.00000X")]:::master
            dbMaster -->|"Transacciones ACID"| binlog
        end

        subgraph REPL ["Replicación Asíncrona MySQL"]
            direction TB
            ioThread["I/O Thread<br/>(Replica_IO_Running: Yes)"]:::docker
            relayLog[("Relay Log")]:::docker
            sqlThread["SQL Thread<br/>(Replica_SQL_Running: Yes)<br/>Seconds_Behind_Source: 0"]:::docker

            ioThread --> relayLog --> sqlThread
        end

        subgraph D_REPLICA ["MySQL 8.0 Replica (Contenedor 'inmobiliaria_db_replica')"]
            direction TB
            dbReplica[("<b>MySQL 8 Replica</b><br/>Puerto: 3307<br/>read_only = 1 (RO)<br/>super_read_only = 1<br/>server_id = 2")]:::replica
        end

        binlog -.->|"Lectura asíncrona de eventos"| ioThread
        sqlThread -.->|"Aplica transacciones a storage"| dbReplica
    end

    poolMaster ==>|"JDBC Master (Escritura directa)"| dbMaster
    poolReplica ==>|"JDBC Replica (Lectura balanceada)"| dbReplica
"""

DIAGRAMS = [
    {
        "id": "01_casos_de_uso_uml",
        "title": "Diagrama de Casos de Uso UML — Sistema Web Century 21",
        "mmd": CU_MMD,
        "width": 2600,
        "height": 1800,
    },
    {
        "id": "02_entidad_relacion",
        "title": "Diagrama Entidad-Relación (DER) — 16 Tablas MySQL",
        "mmd": ER_MMD,
        "width": 2800,
        "height": 2000,
    },
    {
        "id": "03_arquitectura_software",
        "title": "Diagrama de Arquitectura de Software y Read/Write Splitting",
        "mmd": ARCH_MMD,
        "width": 2600,
        "height": 2400,
    },
]

def generate():
    for item in DIAGRAMS:
        diag_id = item["id"]
        title = item["title"]
        code = item["mmd"]
        w = item["width"]
        h = item["height"]

        print(f"\n==================================================")
        print(f"Procesando: {diag_id} ({title})")
        print(f"==================================================")

        # 1. Guardar MMD editable
        mmd_path = os.path.join(OUT_DIR, f"{diag_id}.mmd")
        with open(mmd_path, "w", encoding="utf-8") as f:
            f.write(code.strip() + "\n")
        print(f"  [OK] Archivo editable Mermaid guardado: {mmd_path}")

        # 2. Generar HTML interactivo con exportación SVG
        html_path = os.path.join(OUT_DIR, f"{diag_id}.html")
        html_content = f"""<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="utf-8">
  <title>{title}</title>
  <script src="https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.min.js"></script>
  <style>
    * {{ box-sizing: border-box; margin: 0; padding: 0; }}
    body {{
      background-color: #ffffff;
      padding: 40px;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
      display: inline-block;
    }}
    .header {{
      margin-bottom: 24px;
      border-bottom: 2px solid #e2e8f0;
      padding-bottom: 12px;
    }}
    .header h1 {{
      font-size: 24px;
      color: #0f172a;
    }}
    .header p {{
      font-size: 14px;
      color: #64748b;
    }}
    #diag-container {{
      background: #ffffff;
    }}
    #diag-container svg {{
      max-width: none !important;
    }}
  </style>
</head>
<body>
  <div class="header">
    <h1>{title}</h1>
    <p>Curso Integrador II: Sistemas — UTP | Sistema Web de Gestión Inmobiliaria Century 21</p>
  </div>
  <div id="diag-container"></div>
  <pre id="raw-mermaid" style="display:none;">
{code.strip()}
  </pre>
  <script>
    mermaid.initialize({{
      startOnLoad: false,
      theme: 'default',
      securityLevel: 'loose',
      fontFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif'
    }});
    const mmd = document.getElementById('raw-mermaid').innerText.trim();
    mermaid.render('renderedSvg', mmd).then(res => {{
      document.getElementById('diag-container').innerHTML = res.svg;
      window.isRendered = true;
    }}).catch(err => {{
      document.getElementById('diag-container').innerHTML = '<div style="color:red;padding:20px;">Error al compilar diagrama: ' + err.message + '</div>';
    }});
  </script>
</body>
</html>"""
        with open(html_path, "w", encoding="utf-8") as f:
            f.write(html_content)
        print(f"  [OK] Visor HTML guardado: {html_path}")

        # 3. Extraer SVG puro para edición vectorial
        # Renderizamos via Brave y volcamos el DOM con el SVG ya inyectado
        svg_path = os.path.join(OUT_DIR, f"{diag_id}.svg")
        cmd_dump = [
            "brave-browser",
            "--headless",
            "--no-sandbox",
            "--disable-gpu",
            "--virtual-time-budget=6000",
            "--dump-dom",
            html_path
        ]
        dump_res = subprocess.run(cmd_dump, capture_output=True, text=True)
        svg_matches = re.findall(r"(<svg\b[^>]*>.*?</svg>)", dump_res.stdout, re.DOTALL)
        if svg_matches:
            with open(svg_path, "w", encoding="utf-8") as f:
                f.write('<?xml version="1.0" encoding="UTF-8"?>\n' + svg_matches[0])
            print(f"  [OK] Vector SVG editable guardado: {svg_path} ({len(svg_matches[0])} bytes)")
        else:
            print(f"  [WARN] No se pudo extraer el SVG puro desde el DOM")

        # 4. Capturar captura PNG en alta resolución (Retina 2x)
        raw_png_path = os.path.join(OUT_DIR, f"{diag_id}_raw.png")
        final_png_path = os.path.join(OUT_DIR, f"{diag_id}.png")

        cmd_screenshot = [
            "brave-browser",
            "--headless",
            "--no-sandbox",
            "--disable-gpu",
            "--force-device-scale-factor=2",
            f"--window-size={max(w, 3600)},{max(h, 3200)}",
            "--virtual-time-budget=6000",
            f"--screenshot={raw_png_path}",
            html_path
        ]
        subprocess.run(cmd_screenshot, capture_output=True)

        if os.path.exists(raw_png_path):
            im = Image.open(raw_png_path).convert("RGB")
            # Recortar bordes blancos sobrantes manteniendo margen elegante de 40px
            # Encontramos píxeles que difieran del blanco puro (> 10 unidades)
            mask = im.point(lambda p: 255 if p < 248 else 0).convert("L")
            bbox = mask.getbbox()
            if bbox:
                pad = 40
                crop_box = (
                    max(0, bbox[0] - pad),
                    max(0, bbox[1] - pad),
                    min(im.width, bbox[2] + pad),
                    min(im.height, bbox[3] + pad)
                )
                cropped = im.crop(crop_box)
                cropped.save(final_png_path, "PNG", optimize=True)
                print(f"  [OK] Imagen PNG HD generada y recortada: {final_png_path} ({cropped.size[0]}x{cropped.size[1]} px)")
            else:
                im.save(final_png_path, "PNG", optimize=True)
                print(f"  [OK] Imagen PNG guardada (sin recorte): {final_png_path}")

            if os.path.exists(raw_png_path):
                os.remove(raw_png_path)
        else:
            print(f"  [ERROR] Falló la generación de captura para {diag_id}")

    print("\nProceso finalizado exitosamente.")

if __name__ == "__main__":
    generate()
