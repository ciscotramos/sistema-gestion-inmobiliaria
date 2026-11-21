package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotNull;

public class ContactoAsignarDTO {

    @NotNull(message = "El ID del agente es obligatorio")
    private Integer agenteId;

    public ContactoAsignarDTO() {}

    public ContactoAsignarDTO(Integer agenteId) {
        this.agenteId = agenteId;
    }

    public Integer getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(Integer agenteId) {
        this.agenteId = agenteId;
    }
}
