package com.inmobiliaria.backend.dto;

import java.time.LocalDateTime;

/**
 * DTO de salida para tickets. No expone entidades JPA directamente.
 */
public class TicketResponse {

    private Integer id;
    private String codigo;
    private String titulo;
    private String descripcion;
    private String tipoIncidente;
    private Integer prioridadId;
    private String prioridadNombre;
    private String prioridadColor;
    private Integer slaHoras;
    private Integer estadoId;
    private String estadoNombre;
    private Boolean estadoTerminal;
    private Integer usuarioReportaId;
    private String usuarioReportaNombre;
    private Integer usuarioAsignadoId;
    private String usuarioAsignadoNombre;
    private LocalDateTime fechaLimiteSla;
    private String resolucion;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;
    private Boolean slaVencido;

    public TicketResponse() {}

    // --- Getters y Setters ---

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getTipoIncidente() { return tipoIncidente; }
    public void setTipoIncidente(String tipoIncidente) { this.tipoIncidente = tipoIncidente; }

    public Integer getPrioridadId() { return prioridadId; }
    public void setPrioridadId(Integer prioridadId) { this.prioridadId = prioridadId; }

    public String getPrioridadNombre() { return prioridadNombre; }
    public void setPrioridadNombre(String prioridadNombre) { this.prioridadNombre = prioridadNombre; }

    public String getPrioridadColor() { return prioridadColor; }
    public void setPrioridadColor(String prioridadColor) { this.prioridadColor = prioridadColor; }

    public Integer getSlaHoras() { return slaHoras; }
    public void setSlaHoras(Integer slaHoras) { this.slaHoras = slaHoras; }

    public Integer getEstadoId() { return estadoId; }
    public void setEstadoId(Integer estadoId) { this.estadoId = estadoId; }

    public String getEstadoNombre() { return estadoNombre; }
    public void setEstadoNombre(String estadoNombre) { this.estadoNombre = estadoNombre; }

    public Boolean getEstadoTerminal() { return estadoTerminal; }
    public void setEstadoTerminal(Boolean estadoTerminal) { this.estadoTerminal = estadoTerminal; }

    public Integer getUsuarioReportaId() { return usuarioReportaId; }
    public void setUsuarioReportaId(Integer usuarioReportaId) { this.usuarioReportaId = usuarioReportaId; }

    public String getUsuarioReportaNombre() { return usuarioReportaNombre; }
    public void setUsuarioReportaNombre(String usuarioReportaNombre) { this.usuarioReportaNombre = usuarioReportaNombre; }

    public Integer getUsuarioAsignadoId() { return usuarioAsignadoId; }
    public void setUsuarioAsignadoId(Integer usuarioAsignadoId) { this.usuarioAsignadoId = usuarioAsignadoId; }

    public String getUsuarioAsignadoNombre() { return usuarioAsignadoNombre; }
    public void setUsuarioAsignadoNombre(String usuarioAsignadoNombre) { this.usuarioAsignadoNombre = usuarioAsignadoNombre; }

    public LocalDateTime getFechaLimiteSla() { return fechaLimiteSla; }
    public void setFechaLimiteSla(LocalDateTime fechaLimiteSla) { this.fechaLimiteSla = fechaLimiteSla; }

    public String getResolucion() { return resolucion; }
    public void setResolucion(String resolucion) { this.resolucion = resolucion; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }

    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { this.actualizadoEn = actualizadoEn; }

    public Boolean getSlaVencido() { return slaVencido; }
    public void setSlaVencido(Boolean slaVencido) { this.slaVencido = slaVencido; }
}
