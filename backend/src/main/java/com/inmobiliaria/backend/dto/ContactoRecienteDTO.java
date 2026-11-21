package com.inmobiliaria.backend.dto;

import java.time.LocalDateTime;

public class ContactoRecienteDTO {
    private Integer id;
    private String nombreCliente;
    private String email;
    private String telefono;
    private String tituloPropiedad;
    private String tipo;
    private String mensaje;
    private LocalDateTime creadoEn;

    public ContactoRecienteDTO() {
    }

    public ContactoRecienteDTO(Integer id, String nombreCliente, String email, String telefono, String tituloPropiedad, String tipo, String mensaje, LocalDateTime creadoEn) {
        this.id = id;
        this.nombreCliente = nombreCliente;
        this.email = email;
        this.telefono = telefono;
        this.tituloPropiedad = tituloPropiedad;
        this.tipo = tipo;
        this.mensaje = mensaje;
        this.creadoEn = creadoEn;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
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

    public String getTituloPropiedad() {
        return tituloPropiedad;
    }

    public void setTituloPropiedad(String tituloPropiedad) {
        this.tituloPropiedad = tituloPropiedad;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }
}
