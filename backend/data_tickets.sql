-- =============================================================
-- DATA TICKETS — Datos semilla del módulo de incidencias ITIL
-- Sistema de Gestión Inmobiliaria (Century 21)
-- Curso Integrador II – UTP – Ciclo 2026
-- =============================================================
-- IMPORTANTE: Ejecutar DESPUÉS de schema_tickets.sql
-- Asume que usuarios con id 1-6 ya existen en la BD
-- =============================================================

USE inmobiliaria_db;

SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 1. PRIORIDADES (con SLA acordados)
-- -------------------------------------------------------------
INSERT INTO prioridades (id, nombre, descripcion, sla_horas, color_hex) VALUES
(1, 'P1 - Crítica',  'Impacto total en el negocio; sistema caído o datos comprometidos',       2,  '#DC2626'),
(2, 'P2 - Alta',     'Funcionalidad principal afectada; impacto severo en operaciones',          8,  '#EA580C'),
(3, 'P3 - Media',    'Funcionalidad secundaria afectada; existe solución temporal',             24,  '#CA8A04'),
(4, 'P4 - Baja',     'Mejora menor o consulta; no afecta la operación del sistema',            72,  '#16A34A')
ON DUPLICATE KEY UPDATE descripcion=VALUES(descripcion), sla_horas=VALUES(sla_horas), color_hex=VALUES(color_hex);

-- -------------------------------------------------------------
-- 2. ESTADOS DE TICKET (flujo ITIL básico)
-- -------------------------------------------------------------
INSERT INTO estados_ticket (id, nombre, descripcion, es_terminal, orden) VALUES
(1, 'Abierto',     'Ticket registrado; pendiente de asignación',                     0, 1),
(2, 'En Proceso',  'Ticket asignado; técnico trabajando en la solución',              0, 2),
(3, 'En Espera',   'Ticket pausado pendiente de respuesta del usuario o proveedor',   0, 3),
(4, 'Resuelto',    'Solución aplicada; pendiente de confirmación del usuario',        0, 4),
(5, 'Cerrado',     'Incidencia confirmada como resuelta y cerrada definitivamente',   1, 5)
ON DUPLICATE KEY UPDATE descripcion=VALUES(descripcion), es_terminal=VALUES(es_terminal), orden=VALUES(orden);

-- -------------------------------------------------------------
-- 3. TICKETS DE EJEMPLO (datos académicos realistas)
-- Referencia a usuarios: id=1 (ADMIN), id=2..6 (AGENTES)
-- -------------------------------------------------------------
INSERT INTO tickets
    (codigo, titulo, descripcion, tipo_incidente, prioridad_id, estado_id,
     usuario_reporta_id, usuario_asignado_id, fecha_limite_sla, resolucion, creado_en)
VALUES
-- Ticket 1: Crítico - Software caído (CERRADO)
('INC-2026-0001',
 'Sistema de búsqueda de propiedades no responde',
 'El módulo de búsqueda avanzada de propiedades retorna error 500 desde las 08:00 hs. Los agentes no pueden consultar el inventario. Afecta a todas las sucursales.',
 'Software', 1, 5,
 2, 1,
 DATE_ADD('2026-10-15 08:30:00', INTERVAL 2 HOUR),
 'Se identificó un OutOfMemoryError en el servicio de búsqueda. Se reinició el servidor de aplicaciones y se ajustó el heap de JVM a 2GB. Sistema restaurado a las 09:45 hs.',
 '2026-10-15 08:30:00'),

-- Ticket 2: Alta - Base de Datos (RESUELTO)
('INC-2026-0002',
 'Consultas de reportes tardan más de 30 segundos',
 'Los reportes de comisiones del mes de octubre demoran entre 30 y 60 segundos en generar. El área administrativa no puede cerrar el mes. Se sospecha de índices faltantes.',
 'Base de Datos', 2, 4,
 3, 1,
 DATE_ADD('2026-10-20 10:00:00', INTERVAL 8 HOUR),
 'Se agregaron índices compuestos en las tablas comisiones y operaciones sobre los campos fecha_operacion y agente_id. El tiempo de respuesta bajó a 1.2 segundos.',
 '2026-10-20 10:00:00'),

-- Ticket 3: Media - Red (EN PROCESO)
('INC-2026-0003',
 'Intermitencia en la carga de imágenes de propiedades',
 'Las imágenes de propiedades en el portal web se cargan intermitentemente. Algunos usuarios reportan imágenes rotas. El CDN responde con timeout esporádico.',
 'Red/Conectividad', 3, 2,
 4, 1,
 DATE_ADD('2026-10-25 14:00:00', INTERVAL 24 HOUR),
 NULL,
 '2026-10-25 14:00:00'),

-- Ticket 4: Baja - Operativo (ABIERTO - sin asignar)
('INC-2026-0004',
 'Actualizar plantilla de contrato de alquiler 2027',
 'Se necesita actualizar la plantilla PDF del contrato de alquiler con las cláusulas actualizadas según la nueva normativa 2027. No es urgente; sin impacto operativo.',
 'Operativo', 4, 1,
 5, NULL,
 DATE_ADD('2026-11-01 09:00:00', INTERVAL 72 HOUR),
 NULL,
 '2026-11-01 09:00:00'),

-- Ticket 5: Crítico - Seguridad (EN ESPERA)
('INC-2026-0005',
 'Alerta de acceso no autorizado a panel administrativo',
 'El sistema de monitoreo detectó 3 intentos fallidos de inicio de sesión con la cuenta admin@inmobiliaria.com desde IP 189.254.33.12 (Colombia). Se requiere análisis forense y bloqueo de IP.',
 'Seguridad', 1, 3,
 2, 1,
 DATE_ADD('2026-11-05 07:15:00', INTERVAL 2 HOUR),
 NULL,
 '2026-11-05 07:15:00'),

-- Ticket 6: Media - Software (ABIERTO)
('INC-2026-0006',
 'Error de validación en formulario de registro de propiedad',
 'Al intentar registrar una propiedad con precio mayor a S/. 2,000,000 el formulario arroja un error de validación incorrecto. El campo acepta solo 7 dígitos. Afecta a propiedades de alto valor.',
 'Software', 3, 1,
 6, NULL,
 DATE_ADD('2026-11-07 11:30:00', INTERVAL 24 HOUR),
 NULL,
 '2026-11-07 11:30:00'),

-- Ticket 7: Alta - Base de Datos (EN PROCESO)
('INC-2026-0007',
 'Replicación MySQL detenida en servidor secundario',
 'El monitoreo reporta que la réplica de base de datos tiene un retraso de 4500 segundos (Seconds_Behind_Source). La réplica no procesa eventos del binlog desde las 23:00 hs de ayer.',
 'Base de Datos', 2, 2,
 3, 1,
 DATE_ADD('2026-11-08 06:00:00', INTERVAL 8 HOUR),
 NULL,
 '2026-11-08 06:00:00'),

-- Ticket 8: Baja - Operativo (CERRADO)
('INC-2026-0008',
 'Actualización de datos de contacto de agente Juan Pérez',
 'El agente Juan Pérez solicitó actualizar su número de teléfono y foto de perfil en el sistema. Cambio rutinario de mantenimiento de datos.',
 'Operativo', 4, 5,
 2, 1,
 DATE_ADD('2026-10-10 10:00:00', INTERVAL 72 HOUR),
 'Se actualizó el número de teléfono a +51 999 888 777 y la foto de perfil desde el panel de administración de usuarios.',
 '2026-10-10 10:00:00')
ON DUPLICATE KEY UPDATE titulo=VALUES(titulo);

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================
-- VERIFICACIÓN RÁPIDA
-- =============================================================
SELECT 'prioridades'   AS tabla, COUNT(*) AS registros FROM prioridades
UNION ALL
SELECT 'estados_ticket', COUNT(*) FROM estados_ticket
UNION ALL
SELECT 'tickets',        COUNT(*) FROM tickets;
