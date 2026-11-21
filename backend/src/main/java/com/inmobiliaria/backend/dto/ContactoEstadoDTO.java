package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ContactoEstadoDTO {

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(
        regexp = "^(Pendiente|En atención|Atendido|Convertido|No concretado)$",
        message = "Estado inválido. Debe ser: Pendiente, En atención, Atendido, Convertido, No concretado"
    )
    private String estado;

    public ContactoEstadoDTO() {}

    public ContactoEstadoDTO(String estado) {
        this.estado = estado;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
