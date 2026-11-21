package com.inmobiliaria.backend.dto;

import com.inmobiliaria.backend.model.Operacion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class OperacionResponseDTO {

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

    // Agente
    private Integer agenteId;
    private String agenteNombre;
    private String agenteEmail;

    // Operación
    private String tipo;
    private BigDecimal monto;
    private String moneda;
    private LocalDate fecha;
    private String estado;
    private String observaciones;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;

    public OperacionResponseDTO() {}

    public OperacionResponseDTO(Operacion o) {
        if (o == null) return;
        this.id = o.getId();

        if (o.getCliente() != null) {
            this.clienteId = o.getCliente().getId();
            this.clienteNombre = o.getCliente().getNombre();
            this.clienteApellido = o.getCliente().getApellido();
            this.clienteNombreCompleto = ((o.getCliente().getNombre() != null ? o.getCliente().getNombre() : "") + " " +
                    (o.getCliente().getApellido() != null ? o.getCliente().getApellido() : "")).trim();
            this.clienteEmail = o.getCliente().getEmail();
            this.clienteTelefono = o.getCliente().getTelefono();
        }

        if (o.getPropiedad() != null) {
            this.propiedadId = o.getPropiedad().getId();
            this.propiedadTitulo = o.getPropiedad().getTitulo();
            this.propiedadDireccion = o.getPropiedad().getDireccion();
            this.propiedadPrecio = o.getPropiedad().getPrecio();
            this.propiedadMoneda = o.getPropiedad().getMoneda();
            this.propiedadEstado = o.getPropiedad().getEstado();
        }

        if (o.getAgente() != null) {
            this.agenteId = o.getAgente().getId();
            this.agenteNombre = o.getAgente().getNombre();
            this.agenteEmail = o.getAgente().getEmail();
        }

        this.tipo = o.getTipo();
        this.monto = o.getMonto();
        this.moneda = o.getMoneda();
        this.fecha = o.getFecha();
        this.estado = o.getEstado();
        this.observaciones = o.getObservaciones();
        this.creadoEn = o.getCreadoEn();
        this.actualizadoEn = o.getActualizadoEn();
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
