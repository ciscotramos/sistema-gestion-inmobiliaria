package com.inmobiliaria.backend.dto;

public class ComisionResumenDTO {

    private ComisionMonedaResumenDTO usd;
    private ComisionMonedaResumenDTO pen;

    public ComisionResumenDTO() {
        this.usd = new ComisionMonedaResumenDTO("USD");
        this.pen = new ComisionMonedaResumenDTO("PEN");
    }

    public ComisionResumenDTO(ComisionMonedaResumenDTO usd, ComisionMonedaResumenDTO pen) {
        this.usd = (usd != null) ? usd : new ComisionMonedaResumenDTO("USD");
        this.pen = (pen != null) ? pen : new ComisionMonedaResumenDTO("PEN");
    }

    public ComisionMonedaResumenDTO getUsd() {
        return usd;
    }

    public void setUsd(ComisionMonedaResumenDTO usd) {
        this.usd = usd;
    }

    public ComisionMonedaResumenDTO getPen() {
        return pen;
    }

    public void setPen(ComisionMonedaResumenDTO pen) {
        this.pen = pen;
    }
}
