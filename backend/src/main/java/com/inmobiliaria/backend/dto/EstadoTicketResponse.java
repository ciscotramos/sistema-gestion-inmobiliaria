package com.inmobiliaria.backend.dto;

/**
 * DTO de salida para el catálogo de estados de ticket.
 */
public class EstadoTicketResponse {
    private Integer id;
    private String nombre;
    private String descripcion;
    private Boolean esTerminal;
    private Integer orden;

    public EstadoTicketResponse() {}

    public EstadoTicketResponse(Integer id, String nombre, String descripcion, Boolean esTerminal, Integer orden) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.esTerminal = esTerminal;
        this.orden = orden;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Boolean getEsTerminal() { return esTerminal; }
    public void setEsTerminal(Boolean esTerminal) { this.esTerminal = esTerminal; }
    public Integer getOrden() { return orden; }
    public void setOrden(Integer orden) { this.orden = orden; }
}
