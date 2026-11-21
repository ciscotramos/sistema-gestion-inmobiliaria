package com.inmobiliaria.backend.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Convertidor JPA para sincronizar de manera transparente el estado de la operación
 * con la restricción física de MySQL 'chk_operaciones_estado'.
 *
 * En MySQL, 'chk_operaciones_estado' fue definida con el literal latin1 _latin1'En negociacin',
 * cuya representación física en columnas utf8mb4 corresponde a la secuencia de bytes
 * '456E206E65676F6369616369C383C2B36E' ("En negociaci\u00c3\u00b3n").
 *
 * Este convertidor asegura que:
 * 1. Java / DTOs / Frontend siempre manejen el texto limpio estándar: "En negociación".
 * 2. La base de datos reciba exactamente el valor esperado por el CHECK constraint.
 * 3. Las lecturas de base de datos restauren "En negociación".
 */
@Converter(autoApply = false)
public class OperacionEstadoConverter implements AttributeConverter<String, String> {

    public static final String DB_EN_NEGOCIACION = "En negociaci\u00c3\u00b3n";
    public static final String CLEAN_EN_NEGOCIACION = "En negociación";

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        String trimmed = attribute.trim();
        if (trimmed.equalsIgnoreCase(CLEAN_EN_NEGOCIACION) || trimmed.equalsIgnoreCase(DB_EN_NEGOCIACION)) {
            return DB_EN_NEGOCIACION;
        }
        return trimmed;
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        String trimmed = dbData.trim();
        if (trimmed.equalsIgnoreCase(DB_EN_NEGOCIACION) || trimmed.equalsIgnoreCase(CLEAN_EN_NEGOCIACION)) {
            return CLEAN_EN_NEGOCIACION;
        }
        return trimmed;
    }
}
