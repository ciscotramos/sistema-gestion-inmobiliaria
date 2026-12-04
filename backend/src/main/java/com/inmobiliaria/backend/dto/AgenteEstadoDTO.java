package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Cambio de estado de un usuario: Activo o Inactivo (desactivación lógica, sin borrar). */
public class AgenteEstadoDTO {

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(regexp = "^(Activo|Inactivo)$", message = "El estado debe ser 'Activo' o 'Inactivo'")
    private String estado;

    public AgenteEstadoDTO() {}

    public AgenteEstadoDTO(String estado) {
        this.estado = estado;
    }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
