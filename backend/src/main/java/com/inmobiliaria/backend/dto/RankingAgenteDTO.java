package com.inmobiliaria.backend.dto;

import java.math.BigDecimal;

public class RankingAgenteDTO {
    private Integer agenteId;
    private String nombre;
    private String email;
    private String cargo;
    private long ventasConcretadas;
    private BigDecimal montoVentasUSD;
    private BigDecimal montoVentasPEN;
    private long alquileresActivos;
    private long clientesAsignados;
    private long visitasRealizadas;
    private BigDecimal comisionesGeneradasUSD;
    private BigDecimal comisionesGeneradasPEN;

    public RankingAgenteDTO() {
    }

    public RankingAgenteDTO(
            Integer agenteId,
            String nombre,
            String email,
            String cargo,
            long ventasConcretadas,
            BigDecimal montoVentasUSD,
            BigDecimal montoVentasPEN,
            long alquileresActivos,
            long clientesAsignados,
            long visitasRealizadas,
            BigDecimal comisionesGeneradasUSD,
            BigDecimal comisionesGeneradasPEN
    ) {
        this.agenteId = agenteId;
        this.nombre = nombre;
        this.email = email;
        this.cargo = cargo;
        this.ventasConcretadas = ventasConcretadas;
        this.montoVentasUSD = montoVentasUSD != null ? montoVentasUSD : BigDecimal.ZERO;
        this.montoVentasPEN = montoVentasPEN != null ? montoVentasPEN : BigDecimal.ZERO;
        this.alquileresActivos = alquileresActivos;
        this.clientesAsignados = clientesAsignados;
        this.visitasRealizadas = visitasRealizadas;
        this.comisionesGeneradasUSD = comisionesGeneradasUSD != null ? comisionesGeneradasUSD : BigDecimal.ZERO;
        this.comisionesGeneradasPEN = comisionesGeneradasPEN != null ? comisionesGeneradasPEN : BigDecimal.ZERO;
    }

    public Integer getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(Integer agenteId) {
        this.agenteId = agenteId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public long getVentasConcretadas() {
        return ventasConcretadas;
    }

    public void setVentasConcretadas(long ventasConcretadas) {
        this.ventasConcretadas = ventasConcretadas;
    }

    public BigDecimal getMontoVentasUSD() {
        return montoVentasUSD;
    }

    public void setMontoVentasUSD(BigDecimal montoVentasUSD) {
        this.montoVentasUSD = montoVentasUSD;
    }

    public BigDecimal getMontoVentasPEN() {
        return montoVentasPEN;
    }

    public void setMontoVentasPEN(BigDecimal montoVentasPEN) {
        this.montoVentasPEN = montoVentasPEN;
    }

    public long getAlquileresActivos() {
        return alquileresActivos;
    }

    public void setAlquileresActivos(long alquileresActivos) {
        this.alquileresActivos = alquileresActivos;
    }

    public long getClientesAsignados() {
        return clientesAsignados;
    }

    public void setClientesAsignados(long clientesAsignados) {
        this.clientesAsignados = clientesAsignados;
    }

    public long getVisitasRealizadas() {
        return visitasRealizadas;
    }

    public void setVisitasRealizadas(long visitasRealizadas) {
        this.visitasRealizadas = visitasRealizadas;
    }

    public BigDecimal getComisionesGeneradasUSD() {
        return comisionesGeneradasUSD;
    }

    public void setComisionesGeneradasUSD(BigDecimal comisionesGeneradasUSD) {
        this.comisionesGeneradasUSD = comisionesGeneradasUSD;
    }

    public BigDecimal getComisionesGeneradasPEN() {
        return comisionesGeneradasPEN;
    }

    public void setComisionesGeneradasPEN(BigDecimal comisionesGeneradasPEN) {
        this.comisionesGeneradasPEN = comisionesGeneradasPEN;
    }
}
