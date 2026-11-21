package com.inmobiliaria.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA mapeada a la tabla física 'clientes'.
 * Representa el directorio de compradores, arrendatarios, propietarios e interesados.
 */
@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 100)
    private String apellido;

    @Column(length = 150)
    private String email;

    @Column(length = 30)
    private String telefono;

    @Column(length = 30)
    private String tipo; // 'Arrendatario', 'Propietario', 'Comprador', 'Interesado'

    @Column(nullable = false, length = 50)
    private String origen = "Registro manual"; // 'Registro manual', 'Contacto desde propiedad', 'Contacto general', 'Solicitud de visita'

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "propiedad_interes_id")
    private Propiedad propiedadInteres;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agente_id")
    private Usuario agente;

    @Column(nullable = false, length = 20)
    private String estado = "Activo"; // 'Activo', 'Inactivo'

    @Column(name = "creado_en", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", insertable = false, updatable = false)
    private LocalDateTime actualizadoEn;

    public Cliente() {}

    public Cliente(
            String nombre,
            String apellido,
            String email,
            String telefono,
            String tipo,
            String origen,
            Propiedad propiedadInteres,
            Usuario agente,
            String estado
    ) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.telefono = telefono;
        this.tipo = tipo;
        this.origen = (origen != null && !origen.isBlank()) ? origen : "Registro manual";
        this.propiedadInteres = propiedadInteres;
        this.agente = agente;
        this.estado = (estado != null && !estado.isBlank()) ? estado : "Activo";
    }

    // --- Getters y Setters ---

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

    public Propiedad getPropiedadInteres() {
        return propiedadInteres;
    }

    public void setPropiedadInteres(Propiedad propiedadInteres) {
        this.propiedadInteres = propiedadInteres;
    }

    public Usuario getAgente() {
        return agente;
    }

    public void setAgente(Usuario agente) {
        this.agente = agente;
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
