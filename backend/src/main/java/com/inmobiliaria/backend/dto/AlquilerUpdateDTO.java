package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.time.LocalDate;

public class AlquilerUpdateDTO {

    private Integer clienteId;

    private LocalDate fechaInicio;

    private LocalDate fechaFin;

    @DecimalMin(value = "0.0", inclusive = true, message = "El monto mensual debe ser mayor o igual a 0.")
    private BigDecimal montoMensual;

    private String moneda;

    private String condiciones;

    public AlquilerUpdateDTO() {}

    public AlquilerUpdateDTO(
            Integer clienteId,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            BigDecimal montoMensual,
            String moneda,
            String condiciones
    ) {
        this.clienteId = clienteId;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.montoMensual = montoMensual;
        this.moneda = moneda;
        this.condiciones = condiciones;
    }

    public Integer getClienteId() {
        return clienteId;
    }

    public void setClienteId(Integer clienteId) {
        this.clienteId = clienteId;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public BigDecimal getMontoMensual() {
        return montoMensual;
    }

    public void setMontoMensual(BigDecimal montoMensual) {
        this.montoMensual = montoMensual;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public String getCondiciones() {
        return condiciones;
    }

    public void setCondiciones(String condiciones) {
        this.condiciones = condiciones;
    }
}
