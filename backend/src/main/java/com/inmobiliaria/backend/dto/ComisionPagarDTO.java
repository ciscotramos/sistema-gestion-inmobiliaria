package com.inmobiliaria.backend.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class ComisionPagarDTO {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaPago;

    public ComisionPagarDTO() {}

    public ComisionPagarDTO(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }
}
