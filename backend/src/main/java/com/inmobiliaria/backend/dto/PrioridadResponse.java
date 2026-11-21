package com.inmobiliaria.backend.dto;

/**
 * DTO de salida para el catálogo de prioridades.
 */
public class PrioridadResponse {
    private Integer id;
    private String nombre;
    private String descripcion;
    private Integer slaHoras;
    private String colorHex;

    public PrioridadResponse() {}

    public PrioridadResponse(Integer id, String nombre, String descripcion, Integer slaHoras, String colorHex) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.slaHoras = slaHoras;
        this.colorHex = colorHex;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getSlaHoras() { return slaHoras; }
    public void setSlaHoras(Integer slaHoras) { this.slaHoras = slaHoras; }
    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }
}
