package com.inmobiliaria.backend.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardAdminDTO {
    // --- Propiedades ---
    private long propiedadTotal;
    private long propiedadDisponible;
    private long propiedadReservada;
    private long propiedadVendida;
    private long propiedadAlquilada;
    private long propiedadInactiva;

    // --- Operaciones de Venta ---
    private long ventasConcretadasCount;
    private BigDecimal ventasTotalUSD;
    private BigDecimal ventasTotalPEN;
    private long ventasPipelineCount;

    // --- Alquileres ---
    private long alquileresActivosCount;
    private BigDecimal alquileresMRR_USD;
    private BigDecimal alquileresMRR_PEN;

    // --- Comisiones ---
    private BigDecimal comisionesPagadasUSD;
    private BigDecimal comisionesPagadasPEN;
    private BigDecimal comisionesPendientesUSD;
    private BigDecimal comisionesPendientesPEN;

    // --- Personas ---
    private long agentesActivos;
    private long clientesTotalActivos;
    private long clientesSinAsignar;

    // --- Actividad y Operaciones ---
    private long contactosPendientes;
    private long visitasPendientes;
    private long visitasRealizadas;
    private long ticketsAbiertos;

    // --- Listas ---
    private List<RankingAgenteDTO> rankingAgentes = new ArrayList<>();
    private List<UltimaTransaccionDTO> ultimasTransacciones = new ArrayList<>();
    private List<ProximaVisitaDTO> proximasVisitas = new ArrayList<>();

    public DashboardAdminDTO() {
    }

    public long getPropiedadTotal() {
        return propiedadTotal;
    }

    public void setPropiedadTotal(long propiedadTotal) {
        this.propiedadTotal = propiedadTotal;
    }

    public long getPropiedadDisponible() {
        return propiedadDisponible;
    }

    public void setPropiedadDisponible(long propiedadDisponible) {
        this.propiedadDisponible = propiedadDisponible;
    }

    public long getPropiedadReservada() {
        return propiedadReservada;
    }

    public void setPropiedadReservada(long propiedadReservada) {
        this.propiedadReservada = propiedadReservada;
    }

    public long getPropiedadVendida() {
        return propiedadVendida;
    }

    public void setPropiedadVendida(long propiedadVendida) {
        this.propiedadVendida = propiedadVendida;
    }

    public long getPropiedadAlquilada() {
        return propiedadAlquilada;
    }

    public void setPropiedadAlquilada(long propiedadAlquilada) {
        this.propiedadAlquilada = propiedadAlquilada;
    }

    public long getPropiedadInactiva() {
        return propiedadInactiva;
    }

    public void setPropiedadInactiva(long propiedadInactiva) {
        this.propiedadInactiva = propiedadInactiva;
    }

    public long getVentasConcretadasCount() {
        return ventasConcretadasCount;
    }

    public void setVentasConcretadasCount(long ventasConcretadasCount) {
        this.ventasConcretadasCount = ventasConcretadasCount;
    }

    public BigDecimal getVentasTotalUSD() {
        return ventasTotalUSD;
    }

    public void setVentasTotalUSD(BigDecimal ventasTotalUSD) {
        this.ventasTotalUSD = ventasTotalUSD;
    }

    public BigDecimal getVentasTotalPEN() {
        return ventasTotalPEN;
    }

    public void setVentasTotalPEN(BigDecimal ventasTotalPEN) {
        this.ventasTotalPEN = ventasTotalPEN;
    }

    public long getVentasPipelineCount() {
        return ventasPipelineCount;
    }

    public void setVentasPipelineCount(long ventasPipelineCount) {
        this.ventasPipelineCount = ventasPipelineCount;
    }

    public long getAlquileresActivosCount() {
        return alquileresActivosCount;
    }

    public void setAlquileresActivosCount(long alquileresActivosCount) {
        this.alquileresActivosCount = alquileresActivosCount;
    }

    public BigDecimal getAlquileresMRR_USD() {
        return alquileresMRR_USD;
    }

    public void setAlquileresMRR_USD(BigDecimal alquileresMRR_USD) {
        this.alquileresMRR_USD = alquileresMRR_USD;
    }

    public BigDecimal getAlquileresMRR_PEN() {
        return alquileresMRR_PEN;
    }

    public void setAlquileresMRR_PEN(BigDecimal alquileresMRR_PEN) {
        this.alquileresMRR_PEN = alquileresMRR_PEN;
    }

    public BigDecimal getComisionesPagadasUSD() {
        return comisionesPagadasUSD;
    }

    public void setComisionesPagadasUSD(BigDecimal comisionesPagadasUSD) {
        this.comisionesPagadasUSD = comisionesPagadasUSD;
    }

    public BigDecimal getComisionesPagadasPEN() {
        return comisionesPagadasPEN;
    }

    public void setComisionesPagadasPEN(BigDecimal comisionesPagadasPEN) {
        this.comisionesPagadasPEN = comisionesPagadasPEN;
    }

    public BigDecimal getComisionesPendientesUSD() {
        return comisionesPendientesUSD;
    }

    public void setComisionesPendientesUSD(BigDecimal comisionesPendientesUSD) {
        this.comisionesPendientesUSD = comisionesPendientesUSD;
    }

    public BigDecimal getComisionesPendientesPEN() {
        return comisionesPendientesPEN;
    }

    public void setComisionesPendientesPEN(BigDecimal comisionesPendientesPEN) {
        this.comisionesPendientesPEN = comisionesPendientesPEN;
    }

    public long getAgentesActivos() {
        return agentesActivos;
    }

    public void setAgentesActivos(long agentesActivos) {
        this.agentesActivos = agentesActivos;
    }

    public long getClientesTotalActivos() {
        return clientesTotalActivos;
    }

    public void setClientesTotalActivos(long clientesTotalActivos) {
        this.clientesTotalActivos = clientesTotalActivos;
    }

    public long getClientesSinAsignar() {
        return clientesSinAsignar;
    }

    public void setClientesSinAsignar(long clientesSinAsignar) {
        this.clientesSinAsignar = clientesSinAsignar;
    }

    public long getContactosPendientes() {
        return contactosPendientes;
    }

    public void setContactosPendientes(long contactosPendientes) {
        this.contactosPendientes = contactosPendientes;
    }

    public long getVisitasPendientes() {
        return visitasPendientes;
    }

    public void setVisitasPendientes(long visitasPendientes) {
        this.visitasPendientes = visitasPendientes;
    }

    public long getVisitasRealizadas() {
        return visitasRealizadas;
    }

    public void setVisitasRealizadas(long visitasRealizadas) {
        this.visitasRealizadas = visitasRealizadas;
    }

    public long getTicketsAbiertos() {
        return ticketsAbiertos;
    }

    public void setTicketsAbiertos(long ticketsAbiertos) {
        this.ticketsAbiertos = ticketsAbiertos;
    }

    public List<RankingAgenteDTO> getRankingAgentes() {
        return rankingAgentes;
    }

    public void setRankingAgentes(List<RankingAgenteDTO> rankingAgentes) {
        this.rankingAgentes = rankingAgentes;
    }

    public List<UltimaTransaccionDTO> getUltimasTransacciones() {
        return ultimasTransacciones;
    }

    public void setUltimasTransacciones(List<UltimaTransaccionDTO> ultimasTransacciones) {
        this.ultimasTransacciones = ultimasTransacciones;
    }

    public List<ProximaVisitaDTO> getProximasVisitas() {
        return proximasVisitas;
    }

    public void setProximasVisitas(List<ProximaVisitaDTO> proximasVisitas) {
        this.proximasVisitas = proximasVisitas;
    }
}
