package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class SolicitudVisitaEstadoDTO {

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(
        regexp = "^(Pendiente|Confirmada|Realizada|Cancelada|No asistió)$",
        message = "Estado inválido. Debe ser: Pendiente, Confirmada, Realizada, Cancelada, No asistió"
    )
    private String estado;

    public SolicitudVisitaEstadoDTO() {}

    public SolicitudVisitaEstadoDTO(String estado) {
        this.estado = estado;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
