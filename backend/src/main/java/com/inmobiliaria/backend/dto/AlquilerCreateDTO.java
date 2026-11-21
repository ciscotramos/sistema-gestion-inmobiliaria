package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public class AlquilerCreateDTO {

    @NotNull(message = "El ID del cliente es obligatorio.")
    private Integer clienteId;

    @NotNull(message = "El ID de la propiedad es obligatorio.")
    private Integer propiedadId;

    @NotNull(message = "La fecha de inicio es obligatoria.")
    private LocalDate fechaInicio;

    @NotNull(message = "La fecha de fin es obligatoria.")
    private LocalDate fechaFin;

    @NotNull(message = "El monto mensual es obligatorio.")
    @DecimalMin(value = "0.0", inclusive = true, message = "El monto mensual debe ser mayor o igual a 0.")
    private BigDecimal montoMensual;

    private String moneda; // 'PEN' o 'USD'

    private String estado; // 'Activo', 'Finalizado', 'Pendiente'

    private String condiciones;

    public AlquilerCreateDTO() {}

    public AlquilerCreateDTO(
            Integer clienteId,
            Integer propiedadId,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            BigDecimal montoMensual,
            String moneda,
            String estado,
            String condiciones
    ) {
        this.clienteId = clienteId;
        this.propiedadId = propiedadId;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.montoMensual = montoMensual;
        this.moneda = moneda;
        this.estado = estado;
        this.condiciones = condiciones;
    }

    public Integer getClienteId() {
        return clienteId;
    }

    public void setClienteId(Integer clienteId) {
        this.clienteId = clienteId;
    }

    public Integer getPropiedadId() {
        return propiedadId;
    }

    public void setPropiedadId(Integer propiedadId) {
        this.propiedadId = propiedadId;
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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getCondiciones() {
        return condiciones;
    }

    public void setCondiciones(String condiciones) {
        this.condiciones = condiciones;
    }
}
