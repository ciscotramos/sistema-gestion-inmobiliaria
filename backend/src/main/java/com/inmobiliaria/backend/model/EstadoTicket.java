package com.inmobiliaria.backend.model;

import jakarta.persistence.*;

/**
 * Entidad JPA mapeada a la tabla 'estados_ticket'.
 * Catálogo de estados del ciclo de vida ITIL de un ticket.
 */
@Entity
@Table(name = "estados_ticket")
public class EstadoTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 40, unique = true)
    private String nombre;

    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(name = "es_terminal", nullable = false)
    private Boolean esTerminal = false;

    @Column(nullable = false)
    private Integer orden = 0;

    public EstadoTicket() {}

    // --- Getters y Setters ---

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
