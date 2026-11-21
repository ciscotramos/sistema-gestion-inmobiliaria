package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;

public class OperacionEstadoDTO {

    @NotBlank(message = "El nuevo estado es obligatorio.")
    private String estado;

    private String observaciones;

    public OperacionEstadoDTO() {}

    public OperacionEstadoDTO(String estado, String observaciones) {
        this.estado = estado;
        this.observaciones = observaciones;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
