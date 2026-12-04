package com.inmobiliaria.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Resumen del módulo de reportes del administrador.
 * Cada sección trae el total, el desglose por estado y, cuando aplica, otro desglose
 * (por tipo u origen) y montos separados por moneda (USD y PEN no se suman entre sí).
 */
public record ReporteResumenDTO(
        Filtros filtros,
        LocalDateTime generadoEn,
        Seccion propiedades,
        Seccion operaciones,
        Seccion alquileres,
        Seccion clientes,
        Seccion contactos,
        Seccion comisiones
) {

    public record Filtros(LocalDate desde, LocalDate hasta, String tipoOperacion) {}

    /**
     * @param total     cantidad de registros de la sección dentro de los filtros
     * @param porEstado cantidad por estado
     * @param desglose  cantidad por una segunda dimensión (operación, tipo de cliente, origen...)
     * @param montos    importes por concepto y moneda, por ejemplo "Pagada USD"
     */
    public record Seccion(
            long total,
            Map<String, Long> porEstado,
            Map<String, Long> desglose,
            Map<String, BigDecimal> montos
    ) {}
}
