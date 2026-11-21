package com.inmobiliaria.backend.dto;

import com.inmobiliaria.backend.model.SolicitudVisita;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SolicitudVisitaResponseDTO {

    private Integer id;

    // Cliente info
    private Integer clienteId;
    private String clienteNombre;
    private String clienteApellido;
    private String clienteNombreCompleto;
    private String clienteEmail;
    private String clienteTelefono;

    // Propiedad info
    private Integer propiedadId;
    private String propiedadTitulo;
    private String propiedadDireccion;
    private BigDecimal propiedadPrecio;
    private String propiedadMoneda;

    // Agente info (optional)
    private Integer agenteId;
    private String agenteNombre;
    private String agenteEmail;

    // Visita details
    private LocalDate fechaPreferida;
    private String franjaHoraria;
    private String mensajeAdicional;
    private String estado;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;

    public SolicitudVisitaResponseDTO() {}

    public SolicitudVisitaResponseDTO(SolicitudVisita visita) {
        if (visita != null) {
            this.id = visita.getId();
            this.fechaPreferida = visita.getFechaPreferida();
            this.franjaHoraria = visita.getFranjaHoraria();
            this.mensajeAdicional = visita.getMensajeAdicional();
            this.estado = visita.getEstado();
            this.creadoEn = visita.getCreadoEn();
            this.actualizadoEn = visita.getActualizadoEn();

            if (visita.getCliente() != null) {
                this.clienteId = visita.getCliente().getId();
                this.clienteNombre = visita.getCliente().getNombre();
                this.clienteApellido = visita.getCliente().getApellido();
                String ape = (visita.getCliente().getApellido() != null && !visita.getCliente().getApellido().isBlank())
                        ? " " + visita.getCliente().getApellido().trim() : "";
                this.clienteNombreCompleto = (visita.getCliente().getNombre() != null ? visita.getCliente().getNombre().trim() : "") + ape;
                this.clienteEmail = visita.getCliente().getEmail();
                this.clienteTelefono = visita.getCliente().getTelefono();
            }

            if (visita.getPropiedad() != null) {
                this.propiedadId = visita.getPropiedad().getId();
                this.propiedadTitulo = visita.getPropiedad().getTitulo();
                this.propiedadDireccion = visita.getPropiedad().getDireccion();
                this.propiedadPrecio = visita.getPropiedad().getPrecio();
                this.propiedadMoneda = visita.getPropiedad().getMoneda();
            }

            if (visita.getAgente() != null) {
                this.agenteId = visita.getAgente().getId();
                this.agenteNombre = visita.getAgente().getNombre();
                this.agenteEmail = visita.getAgente().getEmail();
            }
        }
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

    public LocalDate getFechaPreferida() {
        return fechaPreferida;
    }

    public void setFechaPreferida(LocalDate fechaPreferida) {
        this.fechaPreferida = fechaPreferida;
    }

    public String getFranjaHoraria() {
        return franjaHoraria;
    }

    public void setFranjaHoraria(String franjaHoraria) {
        this.franjaHoraria = franjaHoraria;
    }

    public String getMensajeAdicional() {
        return mensajeAdicional;
    }

    public void setMensajeAdicional(String mensajeAdicional) {
        this.mensajeAdicional = mensajeAdicional;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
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
