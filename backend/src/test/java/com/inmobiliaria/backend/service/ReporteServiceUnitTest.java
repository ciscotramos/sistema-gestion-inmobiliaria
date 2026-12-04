package com.inmobiliaria.backend.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReporteServiceUnitTest {

    @Test
    @DisplayName("Repara textos con doble codificación y deja intactos los correctos")
    void reparaDobleCodificacion() {
        assertEquals("En atención", ReporteService.texto("En atenciÃ³n"));
        assertEquals("En atención", ReporteService.texto("En atención"));
        assertEquals("Pendiente", ReporteService.texto(" Pendiente "));
        assertEquals("Sin dato", ReporteService.texto(null));
    }

    @Test
    @DisplayName("Normaliza el tipo de operación y rechaza valores inválidos")
    void normalizaTipoOperacion() {
        assertNull(ReporteService.normalizarTipoOperacion(null));
        assertNull(ReporteService.normalizarTipoOperacion(" "));
        assertEquals("Venta", ReporteService.normalizarTipoOperacion("VENTA"));
        assertEquals("Alquiler", ReporteService.normalizarTipoOperacion("alquiler"));
        assertThrows(IllegalArgumentException.class, () -> ReporteService.normalizarTipoOperacion("Permuta"));
    }
}
