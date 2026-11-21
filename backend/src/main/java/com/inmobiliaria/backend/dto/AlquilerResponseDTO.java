package com.inmobiliaria.backend.dto;

import com.inmobiliaria.backend.model.Alquiler;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class AlquilerResponseDTO {

    private Integer id;

    // Cliente
    private Integer clienteId;
    private String clienteNombre;
    private String clienteApellido;
    private String clienteNombreCompleto;
    private String clienteEmail;
    private String clienteTelefono;

    // Propiedad
    private Integer propiedadId;
    private String propiedadTitulo;
    private String propiedadDireccion;
    private BigDecimal propiedadPrecio;
    private String propiedadMoneda;
    private String propiedadEstado;

    // Agente (resuelto a través de propiedad.agente)
    private Integer agenteId;
    private String agenteNombre;
    private String agenteEmail;

    // Alquiler
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private BigDecimal montoMensual;
    private String moneda;
    private String estado;
    private String condiciones;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;

    public AlquilerResponseDTO() {}

    public AlquilerResponseDTO(Alquiler a) {
        if (a == null) return;
        this.id = a.getId();

        if (a.getCliente() != null) {
            this.clienteId = a.getCliente().getId();
            this.clienteNombre = a.getCliente().getNombre();
            this.clienteApellido = a.getCliente().getApellido();
            this.clienteNombreCompleto = ((a.getCliente().getNombre() != null ? a.getCliente().getNombre() : "") + " " +
                    (a.getCliente().getApellido() != null ? a.getCliente().getApellido() : "")).trim();
            this.clienteEmail = a.getCliente().getEmail();
            this.clienteTelefono = a.getCliente().getTelefono();
        }

        if (a.getPropiedad() != null) {
            this.propiedadId = a.getPropiedad().getId();
            this.propiedadTitulo = a.getPropiedad().getTitulo();
            this.propiedadDireccion = a.getPropiedad().getDireccion();
            this.propiedadPrecio = a.getPropiedad().getPrecio();
            this.propiedadMoneda = a.getPropiedad().getMoneda();
            this.propiedadEstado = a.getPropiedad().getEstado();

            if (a.getPropiedad().getAgente() != null) {
                this.agenteId = a.getPropiedad().getAgente().getId();
                this.agenteNombre = a.getPropiedad().getAgente().getNombre();
                this.agenteEmail = a.getPropiedad().getAgente().getEmail();
            }
        }

        this.fechaInicio = a.getFechaInicio();
        this.fechaFin = a.getFechaFin();
        this.montoMensual = a.getMontoMensual();
        this.moneda = a.getMoneda();
        this.estado = a.getEstado();
        this.condiciones = a.getCondiciones();
        this.creadoEn = a.getCreadoEn();
        this.actualizadoEn = a.getActualizadoEn();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getClienteId() {
        return clienteId;
    }

    public void setClienteId(Integer clienteId) {
        this.clienteId = clienteId;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteApellido() {
        return clienteApellido;
    }

    public void setClienteApellido(String clienteApellido) {
        this.clienteApellido = clienteApellido;
    }

    public String getClienteNombreCompleto() {
        return clienteNombreCompleto;
    }

    public void setClienteNombreCompleto(String clienteNombreCompleto) {
        this.clienteNombreCompleto = clienteNombreCompleto;
    }

    public String getClienteEmail() {
        return clienteEmail;
    }

    public void setClienteEmail(String clienteEmail) {
        this.clienteEmail = clienteEmail;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public void setClienteTelefono(String clienteTelefono) {
        this.clienteTelefono = clienteTelefono;
    }

    public Integer getPropiedadId() {
        return propiedadId;
    }

    public void setPropiedadId(Integer propiedadId) {
        this.propiedadId = propiedadId;
    }

    public String getPropiedadTitulo() {
        return propiedadTitulo;
    }

    public void setPropiedadTitulo(String propiedadTitulo) {
        this.propiedadTitulo = propiedadTitulo;
    }

    public String getPropiedadDireccion() {
        return propiedadDireccion;
    }

    public void setPropiedadDireccion(String propiedadDireccion) {
        this.propiedadDireccion = propiedadDireccion;
    }

    public BigDecimal getPropiedadPrecio() {
        return propiedadPrecio;
    }

    public void setPropiedadPrecio(BigDecimal propiedadPrecio) {
        this.propiedadPrecio = propiedadPrecio;
    }

    public String getPropiedadMoneda() {
        return propiedadMoneda;
    }

    public void setPropiedadMoneda(String propiedadMoneda) {
        this.propiedadMoneda = propiedadMoneda;
    }

    public String getPropiedadEstado() {
        return propiedadEstado;
    }

    public void setPropiedadEstado(String propiedadEstado) {
        this.propiedadEstado = propiedadEstado;
    }

    public Integer getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(Integer agenteId) {
        this.agenteId = agenteId;
    }

    public String getAgenteNombre() {
        return agenteNombre;
    }

    public void setAgenteNombre(String agenteNombre) {
        this.agenteNombre = agenteNombre;
    }

    public String getAgenteEmail() {
        return agenteEmail;
    }

    public void setAgenteEmail(String agenteEmail) {
        this.agenteEmail = agenteEmail;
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

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(LocalDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
