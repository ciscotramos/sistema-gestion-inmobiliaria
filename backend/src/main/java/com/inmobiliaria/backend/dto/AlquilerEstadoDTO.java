package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;

public class AlquilerEstadoDTO {

    @NotBlank(message = "El nuevo estado es obligatorio.")
    private String estado;

    private String condiciones;

    public AlquilerEstadoDTO() {}

    public AlquilerEstadoDTO(String estado, String condiciones) {
        this.estado = estado;
        this.condiciones = condiciones;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getCondiciones() {
        return condiciones;
    }

    public void setCondiciones(String condiciones) {
        this.condiciones = condiciones;
    }
}
