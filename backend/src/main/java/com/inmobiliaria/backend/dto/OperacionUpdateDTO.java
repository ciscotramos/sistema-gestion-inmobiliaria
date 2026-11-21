package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.time.LocalDate;

public class OperacionUpdateDTO {

    private Integer clienteId;

    private Integer agenteId; // Solo editable por ADMIN

    @DecimalMin(value = "0.0", inclusive = true, message = "El monto debe ser mayor o igual a 0.")
    private BigDecimal monto;

    private String moneda;

    private LocalDate fecha;

    private String observaciones;

    public OperacionUpdateDTO() {}

    public OperacionUpdateDTO(
            Integer clienteId,
            Integer agenteId,
            BigDecimal monto,
            String moneda,
            LocalDate fecha,
            String observaciones
    ) {
        this.clienteId = clienteId;
        this.agenteId = agenteId;
        this.monto = monto;
        this.moneda = moneda;
        this.fecha = fecha;
        this.observaciones = observaciones;
    }

    public Integer getClienteId() {
        return clienteId;
    }

    public void setClienteId(Integer clienteId) {
        this.clienteId = clienteId;
    }

    public Integer getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(Integer agenteId) {
        this.agenteId = agenteId;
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

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
