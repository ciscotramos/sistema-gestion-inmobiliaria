-- =============================================================================
-- MIGRACIÓN V2: columna de versión para el bloqueo optimista de propiedades
-- =============================================================================
-- Agrega propiedades.version (usada por @Version en la entidad Propiedad).
--
-- IMPORTANTE: ejecutar en la base de producción (Railway) ANTES de desplegar
-- la versión del backend que incluye @Version. Con
-- spring.jpa.hibernate.ddl-auto=validate, el backend no arranca si la columna
-- no existe.
--
-- Es idempotente: si la columna ya existe, no hace nada.
-- Las bases creadas desde cero con schema_v1.sql ya incluyen la columna.
-- =============================================================================

SET @existe := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'propiedades'
      AND column_name = 'version'
);

SET @sql := IF(@existe = 0,
    'ALTER TABLE propiedades ADD COLUMN version INT NOT NULL DEFAULT 0 AFTER activo',
    'SELECT ''La columna propiedades.version ya existe; no se aplica ningún cambio'' AS aviso');

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Verificación
SELECT column_name, column_type, is_nullable, column_default
FROM information_schema.columns
WHERE table_schema = DATABASE() AND table_name = 'propiedades' AND column_name = 'version';
