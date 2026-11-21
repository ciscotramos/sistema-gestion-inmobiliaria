package com.inmobiliaria.backend.model;

import jakarta.persistence.*;

/**
 * Entidad JPA mapeada a la tabla 'prioridades'.
 * Catálogo de niveles de prioridad con SLA en horas.
 */
@Entity
@Table(name = "prioridades")
public class Prioridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 30, unique = true)
    private String nombre;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Column(name = "sla_horas", nullable = false)
    private Integer slaHoras;

    @Column(name = "color_hex", nullable = false, length = 7)
    private String colorHex = "#6B7280";

    public Prioridad() {}

    // --- Getters y Setters ---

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
