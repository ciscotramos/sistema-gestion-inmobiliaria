package com.inmobiliaria.backend.dto;

import java.time.LocalDate;

public class ProximaVisitaDTO {
    private Integer id;
    private String nombreCliente;
    private String tituloPropiedad;
    private LocalDate fechaPreferida;
    private String franjaHoraria;
    private String estado;
    private String nombreAgente;

    public ProximaVisitaDTO() {
    }

    public ProximaVisitaDTO(Integer id, String nombreCliente, String tituloPropiedad, LocalDate fechaPreferida, String franjaHoraria, String estado, String nombreAgente) {
        this.id = id;
        this.nombreCliente = nombreCliente;
        this.tituloPropiedad = tituloPropiedad;
        this.fechaPreferida = fechaPreferida;
        this.franjaHoraria = franjaHoraria;
        this.estado = estado;
        this.nombreAgente = nombreAgente;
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

    public String getTituloPropiedad() {
        return tituloPropiedad;
    }

    public void setTituloPropiedad(String tituloPropiedad) {
        this.tituloPropiedad = tituloPropiedad;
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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getNombreAgente() {
        return nombreAgente;
    }

    public void setNombreAgente(String nombreAgente) {
        this.nombreAgente = nombreAgente;
    }
}
