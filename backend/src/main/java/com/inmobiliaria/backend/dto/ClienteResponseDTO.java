package com.inmobiliaria.backend.dto;

import com.inmobiliaria.backend.model.Cliente;
import java.time.LocalDateTime;

public class ClienteResponseDTO {

    private Integer id;
    private String nombre;
    private String apellido;
    private String nombreCompleto;
    private String email;
    private String telefono;
    private String tipo;
    private String origen;
    private Integer propiedadInteresId;
    private String propiedadTitulo;
    private Integer agenteId;
    private String agenteNombre;
    private String agenteEmail;
    private String estado;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;

    public ClienteResponseDTO() {}

    public ClienteResponseDTO(Cliente cliente) {
        if (cliente != null) {
            this.id = cliente.getId();
            this.nombre = cliente.getNombre();
            this.apellido = cliente.getApellido();

            String ape = (cliente.getApellido() != null && !cliente.getApellido().isBlank()) ? " " + cliente.getApellido().trim() : "";
            this.nombreCompleto = cliente.getNombre() != null ? (cliente.getNombre().trim() + ape) : "";

            this.email = cliente.getEmail();
            this.telefono = cliente.getTelefono();
            this.tipo = cliente.getTipo();
            this.origen = cliente.getOrigen();
            this.estado = cliente.getEstado();
            this.creadoEn = cliente.getCreadoEn();
            this.actualizadoEn = cliente.getActualizadoEn();

            if (cliente.getPropiedadInteres() != null) {
                this.propiedadInteresId = cliente.getPropiedadInteres().getId();
                this.propiedadTitulo = cliente.getPropiedadInteres().getTitulo();
            }

            if (cliente.getAgente() != null) {
                this.agenteId = cliente.getAgente().getId();
                this.agenteNombre = cliente.getAgente().getNombre();
                this.agenteEmail = cliente.getAgente().getEmail();
            }
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public Integer getPropiedadInteresId() {
        return propiedadInteresId;
    }

    public void setPropiedadInteresId(Integer propiedadInteresId) {
        this.propiedadInteresId = propiedadInteresId;
    }

    public String getPropiedadTitulo() {
        return propiedadTitulo;
    }

    public void setPropiedadTitulo(String propiedadTitulo) {
        this.propiedadTitulo = propiedadTitulo;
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
