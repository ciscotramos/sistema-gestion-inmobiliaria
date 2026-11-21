package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ComisionCreateDTO {

    @NotBlank(message = "El tipo de operación es obligatorio ('Venta' o 'Alquiler')")
    @Pattern(regexp = "^(Venta|Alquiler)$", message = "El tipo de operación debe ser 'Venta' o 'Alquiler'")
    private String tipoOperacion;

    private Integer operacionId;
    private Integer alquilerId;

    public ComisionCreateDTO() {}

    public ComisionCreateDTO(String tipoOperacion, Integer operacionId, Integer alquilerId) {
        this.tipoOperacion = tipoOperacion;
        this.operacionId = operacionId;
        this.alquilerId = alquilerId;
    }

    public String getTipoOperacion() {
        return tipoOperacion;
    }

    public void setTipoOperacion(String tipoOperacion) {
        this.tipoOperacion = tipoOperacion;
    }

    public Integer getOperacionId() {
        return operacionId;
    }

    public void setOperacionId(Integer operacionId) {
        this.operacionId = operacionId;
    }

    public Integer getAlquilerId() {
        return alquilerId;
    }

    public void setAlquilerId(Integer alquilerId) {
        this.alquilerId = alquilerId;
    }
}
