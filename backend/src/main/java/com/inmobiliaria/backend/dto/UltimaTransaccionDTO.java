package com.inmobiliaria.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class UltimaTransaccionDTO {
    private String tipo; // "Venta" o "Alquiler"
    private String descripcion;
    private String estado;
    private BigDecimal monto;
    private String moneda;
    private LocalDate fecha;
    private String nombreAgente;

    public UltimaTransaccionDTO() {
    }

    public UltimaTransaccionDTO(String tipo, String descripcion, String estado, BigDecimal monto, String moneda, LocalDate fecha, String nombreAgente) {
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.estado = estado;
        this.monto = monto;
        this.moneda = moneda;
        this.fecha = fecha;
        this.nombreAgente = nombreAgente;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public String getNombreAgente() {
        return nombreAgente;
    }

    public void setNombreAgente(String nombreAgente) {
        this.nombreAgente = nombreAgente;
    }
}
