package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public class OperacionCreateDTO {

    @NotNull(message = "El ID del cliente es obligatorio.")
    private Integer clienteId;

    @NotNull(message = "El ID de la propiedad es obligatorio.")
    private Integer propiedadId;

    private Integer agenteId; // Opcional para agentes (hereda de la propiedad); editable por ADMIN

    private String tipo = "Venta";

    @NotNull(message = "El monto de la operación es obligatorio.")
    @DecimalMin(value = "0.0", inclusive = true, message = "El monto debe ser mayor o igual a 0.")
    private BigDecimal monto;

    private String moneda; // 'USD' o 'PEN'

    private LocalDate fecha;

    private String estado; // 'En negociación', 'Reservada', 'Concretada', 'Cancelada'

    private String observaciones;

    public OperacionCreateDTO() {}

    public OperacionCreateDTO(
            Integer clienteId,
            Integer propiedadId,
            Integer agenteId,
            String tipo,
            BigDecimal monto,
            String moneda,
            LocalDate fecha,
            String estado,
            String observaciones
    ) {
        this.clienteId = clienteId;
        this.propiedadId = propiedadId;
        this.agenteId = agenteId;
        this.tipo = (tipo != null && !tipo.isBlank()) ? tipo : "Venta";
        this.monto = monto;
        this.moneda = moneda;
        this.fecha = fecha;
        this.estado = estado;
        this.observaciones = observaciones;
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

    public Integer getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(Integer agenteId) {
        this.agenteId = agenteId;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
