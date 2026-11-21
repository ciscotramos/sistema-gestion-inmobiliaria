package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para crear o actualizar un ticket.
 * El usuarioReportaId NO viene del body — se extrae del JWT en el servicio.
 */
public class TicketRequest {

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 200, message = "El título no puede superar 200 caracteres")
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;

    @NotBlank(message = "El tipo de incidente es obligatorio")
    @Pattern(
        regexp = "Software|Base de Datos|Red/Conectividad|Seguridad|Operativo",
        message = "Tipo de incidente inválido. Opciones: Software, Base de Datos, Red/Conectividad, Seguridad, Operativo"
    )
    private String tipoIncidente;

    @NotNull(message = "La prioridad es obligatoria")
    private Integer prioridadId;

    // Solo ADMIN puede asignar un usuario al ticket
    private Integer usuarioAsignadoId;

    // Solo ADMIN puede cambiar el estado
    private Integer estadoId;

    // Solo ADMIN puede agregar resolución al cerrar
    private String resolucion;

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
