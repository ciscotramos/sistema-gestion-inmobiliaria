package com.inmobiliaria.backend.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OperacionEstadoConverterUnitTest {

    private final OperacionEstadoConverter converter = new OperacionEstadoConverter();

    @Test
    @DisplayName("Escribe en la base el estado limpio, también si llega con doble codificación")
    void escribeValorLimpio() {
        assertEquals("En negociación", converter.convertToDatabaseColumn("En negociación"));
        assertEquals("En negociación", converter.convertToDatabaseColumn("En negociaciÃ³n"));
        assertEquals("Reservada", converter.convertToDatabaseColumn(" Reservada "));
        assertNull(converter.convertToDatabaseColumn(null));
    }

    @Test
    @DisplayName("Al leer repara los valores de bases antiguas cargadas en latin1")
    void leeYRepara() {
        assertEquals("En negociación", converter.convertToEntityAttribute("En negociaciÃ³n"));
        assertEquals("Concretada", converter.convertToEntityAttribute("Concretada"));
        assertNull(converter.convertToEntityAttribute(null));
    }
}
