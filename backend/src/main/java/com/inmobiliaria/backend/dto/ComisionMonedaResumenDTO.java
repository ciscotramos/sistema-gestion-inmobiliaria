package com.inmobiliaria.backend.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ComisionMonedaResumenDTO {

    private String moneda;
    private BigDecimal totalGenerado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private BigDecimal totalPendiente = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private BigDecimal totalPagado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private BigDecimal totalCancelado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private long cantidadTotal = 0;
    private long cantidadPendiente = 0;
    private long cantidadPagada = 0;
    private long cantidadCancelada = 0;

    public ComisionMonedaResumenDTO() {}

    public ComisionMonedaResumenDTO(String moneda) {
        this.moneda = moneda;
    }

    public void acumular(String estado, BigDecimal monto) {
        if (monto == null) return;
        monto = monto.setScale(2, RoundingMode.HALF_UP);
        this.totalGenerado = this.totalGenerado.add(monto);
        this.cantidadTotal++;

        if ("Pendiente".equalsIgnoreCase(estado)) {
            this.totalPendiente = this.totalPendiente.add(monto);
            this.cantidadPendiente++;
        } else if ("Pagada".equalsIgnoreCase(estado)) {
            this.totalPagado = this.totalPagado.add(monto);
            this.cantidadPagada++;
        } else if ("Cancelada".equalsIgnoreCase(estado)) {
            this.totalCancelado = this.totalCancelado.add(monto);
            this.cantidadCancelada++;
        }
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public BigDecimal getTotalGenerado() {
        return totalGenerado;
    }

    public void setTotalGenerado(BigDecimal totalGenerado) {
        this.totalGenerado = totalGenerado;
    }

    public BigDecimal getTotalPendiente() {
        return totalPendiente;
    }

    public void setTotalPendiente(BigDecimal totalPendiente) {
        this.totalPendiente = totalPendiente;
    }

    public BigDecimal getTotalPagado() {
        return totalPagado;
    }

    public void setTotalPagado(BigDecimal totalPagado) {
        this.totalPagado = totalPagado;
    }

    public BigDecimal getTotalCancelado() {
        return totalCancelado;
    }

    public void setTotalCancelado(BigDecimal totalCancelado) {
        this.totalCancelado = totalCancelado;
    }

    public long getCantidadTotal() {
        return cantidadTotal;
    }

    public void setCantidadTotal(long cantidadTotal) {
        this.cantidadTotal = cantidadTotal;
    }

    public long getCantidadPendiente() {
        return cantidadPendiente;
    }

    public void setCantidadPendiente(long cantidadPendiente) {
        this.cantidadPendiente = cantidadPendiente;
    }

    public long getCantidadPagada() {
        return cantidadPagada;
    }

    public void setCantidadPagada(long cantidadPagada) {
        this.cantidadPagada = cantidadPagada;
    }

    public long getCantidadCancelada() {
        return cantidadCancelada;
    }

    public void setCantidadCancelada(long cantidadCancelada) {
        this.cantidadCancelada = cantidadCancelada;
    }
}
