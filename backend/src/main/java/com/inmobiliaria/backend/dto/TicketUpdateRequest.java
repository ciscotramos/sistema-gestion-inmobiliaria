package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para actualizar un ticket (campos opcionales).
 * Permite actualización parcial por parte de administradores.
 */
public class TicketUpdateRequest {

    @Size(max = 200, message = "El título no puede superar 200 caracteres")
    private String titulo;

    private String descripcion;

    @Pattern(
        regexp = "Software|Base de Datos|Red/Conectividad|Seguridad|Operativo",
        message = "Tipo de incidente inválido. Opciones: Software, Base de Datos, Red/Conectividad, Seguridad, Operativo"
    )
    private String tipoIncidente;

    private Integer prioridadId;
    private Integer usuarioAsignadoId;
    private Integer estadoId;
    private String resolucion;

    public TicketUpdateRequest() {}

    // --- Getters y Setters ---

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getTipoIncidente() { return tipoIncidente; }
    public void setTipoIncidente(String tipoIncidente) { this.tipoIncidente = tipoIncidente; }

    public Integer getPrioridadId() { return prioridadId; }
    public void setPrioridadId(Integer prioridadId) { this.prioridadId = prioridadId; }

    public Integer getUsuarioAsignadoId() { return usuarioAsignadoId; }
    public void setUsuarioAsignadoId(Integer usuarioAsignadoId) { this.usuarioAsignadoId = usuarioAsignadoId; }

    public Integer getEstadoId() { return estadoId; }
    public void setEstadoId(Integer estadoId) { this.estadoId = estadoId; }

    public String getResolucion() { return resolucion; }
    public void setResolucion(String resolucion) { this.resolucion = resolucion; }
}
