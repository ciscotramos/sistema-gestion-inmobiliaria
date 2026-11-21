package com.inmobiliaria.backend.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardAgenteDTO {
    // --- Propiedades asignadas ---
    private long propiedadesTotal;
    private long propiedadesDisponibles;
    private long propiedadesReservadas;
    private long propiedadesVendidas;
    private long propiedadesAlquiladas;
    private long propiedadesInactivas;

    // --- Clientes asignados ---
    private long clientesActivos;

    // --- Contactos ---
    private long contactosPendientes;
    private long contactosAtendidos;
    private long contactosTotal;

    // --- Visitas ---
    private long visitasPendientes;
    private long visitasConfirmadas;
    private long visitasRealizadas;

    // --- Ventas Concretadas y Pipeline ---
    private long ventasConcretadasCount;
    private BigDecimal ventasTotalUSD;
    private BigDecimal ventasTotalPEN;
    private long ventasPipelineCount;

    // --- Alquileres Activos (atribución por propiedad.agente_id) ---
    private long alquileresActivosCount;
    private BigDecimal alquileresMRR_USD;
    private BigDecimal alquileresMRR_PEN;

    // --- Comisiones Personales ---
    private BigDecimal comisionesGeneradasUSD;
    private BigDecimal comisionesGeneradasPEN;
    private BigDecimal comisionesPagadasUSD;
    private BigDecimal comisionesPagadasPEN;
    private BigDecimal comisionesPendientesUSD;
    private BigDecimal comisionesPendientesPEN;

    // --- Soporte / Incidencias ---
    private long misTicketsAbiertos;

    // --- Visitas vencidas pendientes de regularización ---
    private long visitasVencidasCount;
    private List<ProximaVisitaDTO> visitasVencidas = new ArrayList<>();

    // --- Listados Personales ---
    private List<UltimaTransaccionDTO> ultimasOperaciones = new ArrayList<>();
    private List<ProximaVisitaDTO> proximasVisitas = new ArrayList<>();
    private List<ContactoRecienteDTO> contactosRecientes = new ArrayList<>();

    public DashboardAgenteDTO() {
    }

    public long getPropiedadesTotal() {
        return propiedadesTotal;
    }

    public void setPropiedadesTotal(long propiedadesTotal) {
        this.propiedadesTotal = propiedadesTotal;
    }

    public long getPropiedadesDisponibles() {
        return propiedadesDisponibles;
    }

    public void setPropiedadesDisponibles(long propiedadesDisponibles) {
        this.propiedadesDisponibles = propiedadesDisponibles;
    }

    public long getPropiedadesReservadas() {
        return propiedadesReservadas;
    }

    public void setPropiedadesReservadas(long propiedadesReservadas) {
        this.propiedadesReservadas = propiedadesReservadas;
    }

    public long getPropiedadesVendidas() {
        return propiedadesVendidas;
    }

    public void setPropiedadesVendidas(long propiedadesVendidas) {
        this.propiedadesVendidas = propiedadesVendidas;
    }

    public long getPropiedadesAlquiladas() {
        return propiedadesAlquiladas;
    }

    public void setPropiedadesAlquiladas(long propiedadesAlquiladas) {
        this.propiedadesAlquiladas = propiedadesAlquiladas;
    }

    public long getPropiedadesInactivas() {
        return propiedadesInactivas;
    }

    public void setPropiedadesInactivas(long propiedadesInactivas) {
        this.propiedadesInactivas = propiedadesInactivas;
    }

    public long getClientesActivos() {
        return clientesActivos;
    }

    public void setClientesActivos(long clientesActivos) {
        this.clientesActivos = clientesActivos;
    }

    public long getContactosPendientes() {
        return contactosPendientes;
    }

    public void setContactosPendientes(long contactosPendientes) {
        this.contactosPendientes = contactosPendientes;
    }

    public long getContactosAtendidos() {
        return contactosAtendidos;
    }

    public void setContactosAtendidos(long contactosAtendidos) {
        this.contactosAtendidos = contactosAtendidos;
    }

    public long getContactosTotal() {
        return contactosTotal;
    }

    public void setContactosTotal(long contactosTotal) {
        this.contactosTotal = contactosTotal;
    }

    public long getVisitasPendientes() {
        return visitasPendientes;
    }

    public void setVisitasPendientes(long visitasPendientes) {
        this.visitasPendientes = visitasPendientes;
    }

    public long getVisitasConfirmadas() {
        return visitasConfirmadas;
    }

    public void setVisitasConfirmadas(long visitasConfirmadas) {
        this.visitasConfirmadas = visitasConfirmadas;
    }

    public long getVisitasRealizadas() {
        return visitasRealizadas;
    }

    public void setVisitasRealizadas(long visitasRealizadas) {
        this.visitasRealizadas = visitasRealizadas;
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

    public long getMisTicketsAbiertos() {
        return misTicketsAbiertos;
    }

    public void setMisTicketsAbiertos(long misTicketsAbiertos) {
        this.misTicketsAbiertos = misTicketsAbiertos;
    }

    public List<UltimaTransaccionDTO> getUltimasOperaciones() {
        return ultimasOperaciones;
    }

    public void setUltimasOperaciones(List<UltimaTransaccionDTO> ultimasOperaciones) {
        this.ultimasOperaciones = ultimasOperaciones;
    }

    public List<ProximaVisitaDTO> getProximasVisitas() {
        return proximasVisitas;
    }

    public void setProximasVisitas(List<ProximaVisitaDTO> proximasVisitas) {
        this.proximasVisitas = proximasVisitas;
    }

    public List<ContactoRecienteDTO> getContactosRecientes() {
        return contactosRecientes;
    }

    public void setContactosRecientes(List<ContactoRecienteDTO> contactosRecientes) {
        this.contactosRecientes = contactosRecientes;
    }

    public long getVisitasVencidasCount() {
        return visitasVencidasCount;
    }

    public void setVisitasVencidasCount(long visitasVencidasCount) {
        this.visitasVencidasCount = visitasVencidasCount;
    }

    public List<ProximaVisitaDTO> getVisitasVencidas() {
        return visitasVencidas;
    }

    public void setVisitasVencidas(List<ProximaVisitaDTO> visitasVencidas) {
        this.visitasVencidas = visitasVencidas;
    }
}
