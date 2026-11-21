package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SeguimientoCreateDTO {

    @NotBlank(message = "La nota de seguimiento es obligatoria")
    @Size(min = 3, max = 2000, message = "La nota debe tener entre 3 y 2000 caracteres")
    private String nota;

    public SeguimientoCreateDTO() {}

    public SeguimientoCreateDTO(String nota) {
        this.nota = nota;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }
}
