-- =============================================================
-- SCHEMA TICKETS — Módulo de Gestión de Incidencias ITIL
-- Sistema de Gestión Inmobiliaria (Century 21)
-- Curso Integrador II – UTP – Ciclo 2026
-- =============================================================
-- IMPORTANTE: Este script crea SOLO las 3 nuevas tablas.
-- NO modifica las 13 tablas inmobiliarias existentes.
-- =============================================================

USE inmobiliaria_db;

SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 1. TABLA: prioridades
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS prioridades (
    id              INT           NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(30)   NOT NULL,
    descripcion     VARCHAR(150)  NOT NULL,
    sla_horas       INT           NOT NULL COMMENT 'Horas máximas para resolver el ticket (SLA)',
    color_hex       VARCHAR(7)    NOT NULL DEFAULT '#6B7280' COMMENT 'Color HEX para visualización en UI',

    PRIMARY KEY (id),
    UNIQUE KEY uq_prioridades_nombre (nombre),
    CONSTRAINT chk_prioridades_sla CHECK (sla_horas > 0),
    CONSTRAINT chk_prioridades_color CHECK (color_hex REGEXP '^#[0-9A-Fa-f]{6}$')
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Catálogo de prioridades de tickets ITIL con definición de SLA';

-- -------------------------------------------------------------
-- 2. TABLA: estados_ticket
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS estados_ticket (
    id              INT           NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(40)   NOT NULL,
    descripcion     VARCHAR(200)  NOT NULL,
    es_terminal     TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '1 = estado final; no permite más transiciones',
    orden           INT           NOT NULL DEFAULT 0 COMMENT 'Orden de visualización en el flujo',

    PRIMARY KEY (id),
    UNIQUE KEY uq_estados_nombre (nombre),
    CONSTRAINT chk_estados_terminal CHECK (es_terminal IN (0, 1))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Catálogo de estados del ciclo de vida de tickets (flujo ITIL)';

-- -------------------------------------------------------------
-- 3. TABLA: tickets
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tickets (
    id                  INT           NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(20)   NOT NULL COMMENT 'Código único, formato INC-AAAA-XXXX',
    titulo              VARCHAR(200)  NOT NULL,
    descripcion         TEXT          NOT NULL,
    tipo_incidente      VARCHAR(50)   NOT NULL,
    prioridad_id        INT           NOT NULL,
    estado_id           INT           NOT NULL,
    usuario_reporta_id  INT           NOT NULL COMMENT 'FK → usuarios.id: quien abre el ticket',
    usuario_asignado_id INT           NULL     COMMENT 'FK → usuarios.id: agente/admin asignado',
    fecha_limite_sla    DATETIME      NOT NULL COMMENT 'Calculado en backend: creado_en + sla_horas',
    resolucion          TEXT          NULL     COMMENT 'Notas de resolución al cerrar',
    creado_en           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uq_tickets_codigo (codigo),
    CONSTRAINT fk_tickets_prioridad
        FOREIGN KEY (prioridad_id)        REFERENCES prioridades   (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_tickets_estado
        FOREIGN KEY (estado_id)           REFERENCES estados_ticket (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_tickets_reporta
        FOREIGN KEY (usuario_reporta_id)  REFERENCES usuarios       (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_tickets_asignado
        FOREIGN KEY (usuario_asignado_id) REFERENCES usuarios       (id) ON DELETE SET NULL  ON UPDATE CASCADE,
    CONSTRAINT chk_tickets_tipo CHECK (
        tipo_incidente IN ('Software', 'Base de Datos', 'Red/Conectividad', 'Seguridad', 'Operativo')
    ),
    INDEX idx_tickets_estado     (estado_id),
    INDEX idx_tickets_prioridad  (prioridad_id),
    INDEX idx_tickets_reporta    (usuario_reporta_id),
    INDEX idx_tickets_asignado   (usuario_asignado_id),
    INDEX idx_tickets_creado_en  (creado_en)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Tickets de incidencias ITIL del sistema inmobiliario';

SET FOREIGN_KEY_CHECKS = 1;
