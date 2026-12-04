package com.inmobiliaria.backend.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.nio.charset.StandardCharsets;

/**
 * Normaliza el estado de la operación entre Java y MySQL.
 *
 * Historia: la base original del equipo se creó cargando schema_v1.sql y data.sql
 * con el cliente en latin1, por lo que los textos con tilde quedaron con doble
 * codificación (por ejemplo "En negociaciÃ³n") y este convertidor escribía
 * ese valor alterado para cumplir el CHECK chk_operaciones_estado.
 *
 * Ahora los scripts se cargan en utf8mb4 y el CHECK contiene el texto correcto:
 * - Hacia la base siempre se escribe el valor limpio ("En negociación").
 * - Al leer, si encuentra un valor con doble codificación (bases antiguas), lo repara.
 */
@Converter(autoApply = false)
public class OperacionEstadoConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return attribute == null ? null : reparar(attribute.trim());
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return dbData == null ? null : reparar(dbData.trim());
    }

    /** Repara un texto UTF-8 que fue leído como latin1 (doble codificación). */
    static String reparar(String valor) {
        if (valor.indexOf('Ã') < 0 && valor.indexOf('Â') < 0) {
            return valor;
        }
        String reparado = new String(valor.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        return reparado.contains("�") ? valor : reparado;
    }
}
