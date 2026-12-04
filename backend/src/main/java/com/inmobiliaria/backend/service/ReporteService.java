package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.ReporteResumenDTO;
import com.inmobiliaria.backend.dto.ReporteResumenDTO.Filtros;
import com.inmobiliaria.backend.dto.ReporteResumenDTO.Seccion;
import com.inmobiliaria.backend.model.*;
import com.inmobiliaria.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Reportes gerenciales con datos reales de la base.
 *
 * Las consultas son de solo lectura (@Transactional(readOnly = true)), por lo que el
 * RoutingDataSource las envía a la Replica y no cargan al Master. Para el volumen del
 * MVP se agregan en memoria; con más datos convendría pasar a consultas GROUP BY.
 */
@Service
public class ReporteService {

    public static final List<String> SECCIONES =
            List.of("propiedades", "operaciones", "alquileres", "clientes", "contactos", "comisiones");

    private final PropiedadRepository propiedadRepository;
    private final OperacionRepository operacionRepository;
    private final AlquilerRepository alquilerRepository;
    private final ClienteRepository clienteRepository;
    private final ContactoRepository contactoRepository;
    private final ComisionRepository comisionRepository;

    public ReporteService(PropiedadRepository propiedadRepository,
                          OperacionRepository operacionRepository,
                          AlquilerRepository alquilerRepository,
                          ClienteRepository clienteRepository,
                          ContactoRepository contactoRepository,
                          ComisionRepository comisionRepository) {
        this.propiedadRepository = propiedadRepository;
        this.operacionRepository = operacionRepository;
        this.alquilerRepository = alquilerRepository;
        this.clienteRepository = clienteRepository;
        this.contactoRepository = contactoRepository;
        this.comisionRepository = comisionRepository;
    }

    @Transactional(readOnly = true)
    public ReporteResumenDTO generarResumen(LocalDate desde, LocalDate hasta, String tipoOperacion) {
        String tipo = normalizarTipoOperacion(tipoOperacion);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'.");
        }
        boolean incluyeVentas = tipo == null || "Venta".equals(tipo);
        boolean incluyeAlquileres = tipo == null || "Alquiler".equals(tipo);

        // Propiedades: por fecha de registro y tipo de operación de la propiedad
        List<Propiedad> propiedades = propiedadRepository.findAll().stream()
                .filter(p -> enRango(fecha(p.getCreadoEn()), desde, hasta))
                .filter(p -> tipo == null || tipo.equalsIgnoreCase(p.getOperacion()))
                .toList();
        Seccion secPropiedades = new Seccion(
                propiedades.size(),
                contar(propiedades, Propiedad::getEstado),
                contar(propiedades, Propiedad::getOperacion),
                Map.of());

        // Operaciones de venta: por fecha de la operación
        List<Operacion> operaciones = !incluyeVentas ? List.of() : operacionRepository.findAll().stream()
                .filter(o -> enRango(o.getFecha(), desde, hasta))
                .toList();
        Seccion secOperaciones = new Seccion(
                operaciones.size(),
                contar(operaciones, Operacion::getEstado),
                Map.of(),
                sumar(operaciones.stream().filter(o -> "Concretada".equals(texto(o.getEstado()))).toList(),
                        o -> "Concretadas " + o.getMoneda(), Operacion::getMonto));

        // Alquileres: por fecha de inicio del contrato
        List<Alquiler> alquileres = !incluyeAlquileres ? List.of() : alquilerRepository.findAll().stream()
                .filter(a -> enRango(a.getFechaInicio(), desde, hasta))
                .toList();
        Seccion secAlquileres = new Seccion(
                alquileres.size(),
                contar(alquileres, Alquiler::getEstado),
                Map.of(),
                sumar(alquileres.stream().filter(a -> "Activo".equals(texto(a.getEstado()))).toList(),
                        a -> "Renta mensual activa " + a.getMoneda(), Alquiler::getMontoMensual));

        // Clientes y prospectos: por fecha de registro
        List<Cliente> clientes = clienteRepository.findAll().stream()
                .filter(c -> enRango(fecha(c.getCreadoEn()), desde, hasta))
                .toList();
        Seccion secClientes = new Seccion(
                clientes.size(),
                contar(clientes, Cliente::getEstado),
                contar(clientes, c -> c.getTipo() == null ? "Sin tipo" : c.getTipo()),
                Map.of());

        // Contactos (embudo comercial): por fecha de registro
        List<Contacto> contactos = contactoRepository.findAll().stream()
                .filter(c -> enRango(fecha(c.getCreadoEn()), desde, hasta))
                .toList();
        Seccion secContactos = new Seccion(
                contactos.size(),
                contar(contactos, Contacto::getEstado),
                contar(contactos, Contacto::getTipo),
                Map.of());

        // Comisiones: por fecha de cálculo y tipo de operación que las originó
        List<Comision> comisiones = comisionRepository.findAll().stream()
                .filter(c -> enRango(c.getFechaCalculo(), desde, hasta))
                .filter(c -> tipo == null || tipo.equalsIgnoreCase(c.getTipoOperacion()))
                .toList();
        Seccion secComisiones = new Seccion(
                comisiones.size(),
                contar(comisiones, Comision::getEstado),
                contar(comisiones, Comision::getTipoOperacion),
                sumar(comisiones, c -> texto(c.getEstado()) + " " + c.getMoneda(), Comision::getMontoComision));

        return new ReporteResumenDTO(
                new Filtros(desde, hasta, tipo),
                LocalDateTime.now(),
                secPropiedades, secOperaciones, secAlquileres, secClientes, secContactos, secComisiones);
    }

    /**
     * Exporta el resumen en CSV (separador ';' y BOM UTF-8, para que Excel muestre bien
     * las tildes). seccion = una de SECCIONES o "completo".
     */
    @Transactional(readOnly = true)
    public byte[] exportarCsv(String seccion, LocalDate desde, LocalDate hasta, String tipoOperacion) {
        String sec = seccion == null ? "completo" : seccion.trim().toLowerCase();
        if (!"completo".equals(sec) && !SECCIONES.contains(sec)) {
            throw new IllegalArgumentException("Sección no válida. Valores: completo, " + String.join(", ", SECCIONES));
        }
        ReporteResumenDTO r = generarResumen(desde, hasta, tipoOperacion);

        StringBuilder csv = new StringBuilder("﻿");
        csv.append("Reporte;Sistema Web de Gestión Inmobiliaria\n");
        csv.append("Generado;").append(r.generadoEn().withNano(0)).append('\n');
        csv.append("Desde;").append(r.filtros().desde() == null ? "" : r.filtros().desde()).append('\n');
        csv.append("Hasta;").append(r.filtros().hasta() == null ? "" : r.filtros().hasta()).append('\n');
        csv.append("Tipo de operación;").append(r.filtros().tipoOperacion() == null ? "Todos" : r.filtros().tipoOperacion()).append("\n\n");
        csv.append("Sección;Dimensión;Categoría;Valor\n");

        Map<String, Seccion> todas = new LinkedHashMap<>();
        todas.put("propiedades", r.propiedades());
        todas.put("operaciones", r.operaciones());
        todas.put("alquileres", r.alquileres());
        todas.put("clientes", r.clientes());
        todas.put("contactos", r.contactos());
        todas.put("comisiones", r.comisiones());

        todas.forEach((nombre, s) -> {
            if (!"completo".equals(sec) && !sec.equals(nombre)) {
                return;
            }
            fila(csv, nombre, "Total", "Total", String.valueOf(s.total()));
            s.porEstado().forEach((k, v) -> fila(csv, nombre, "Estado", k, String.valueOf(v)));
            s.desglose().forEach((k, v) -> fila(csv, nombre, "Desglose", k, String.valueOf(v)));
            s.montos().forEach((k, v) -> fila(csv, nombre, "Monto", k, v.toPlainString()));
        });
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ utilidades

    static String normalizarTipoOperacion(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return null;
        }
        if ("venta".equalsIgnoreCase(tipo.trim())) return "Venta";
        if ("alquiler".equalsIgnoreCase(tipo.trim())) return "Alquiler";
        throw new IllegalArgumentException("tipoOperacion debe ser 'Venta' o 'Alquiler'.");
    }

    /**
     * Corrige textos que se guardaron con doble codificación (por ejemplo "En atenci\u00c3\u00b3n"
     * cuando el script se cargó en latin1) para que el reporte muestre "En atención".
     */
    static String texto(String valor) {
        if (valor == null) {
            return "Sin dato";
        }
        String limpio = valor.trim();
        if (limpio.indexOf('\u00C3') >= 0 || limpio.indexOf('\u00C2') >= 0) {
            String reparado = new String(limpio.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
            if (!reparado.contains("�")) {
                return reparado;
            }
        }
        return limpio;
    }

    private static LocalDate fecha(LocalDateTime t) {
        return t == null ? null : t.toLocalDate();
    }

    private static boolean enRango(LocalDate f, LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) return true;
        if (f == null) return false;
        return (desde == null || !f.isBefore(desde)) && (hasta == null || !f.isAfter(hasta));
    }

    private static <T> Map<String, Long> contar(List<T> items, Function<T, String> clave) {
        return items.stream().collect(Collectors.groupingBy(
                i -> texto(clave.apply(i)), TreeMap::new, Collectors.counting()));
    }

    private static <T> Map<String, BigDecimal> sumar(List<T> items, Function<T, String> clave, Function<T, BigDecimal> monto) {
        return items.stream()
                .filter(((Predicate<T>) i -> monto.apply(i) != null))
                .collect(Collectors.groupingBy(clave, TreeMap::new,
                        Collectors.reducing(BigDecimal.ZERO, monto, BigDecimal::add)));
    }

    private static void fila(StringBuilder csv, String seccion, String dimension, String categoria, String valor) {
        csv.append(seccion).append(';').append(dimension).append(';')
                .append(categoria.replace(";", ",")).append(';').append(valor).append('\n');
    }
}
