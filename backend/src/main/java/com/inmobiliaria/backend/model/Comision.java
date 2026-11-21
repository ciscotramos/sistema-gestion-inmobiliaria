package com.inmobiliaria.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entidad JPA mapeada a la tabla 'comisiones'.
 * Representa comisiones devengadas por los agentes inmobiliarios
 * por operaciones de Venta o contratos de Alquiler.
 */
@Entity
@Table(name = "comisiones")
public class Comision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "tipo_operacion", nullable = false, length = 20)
    private String tipoOperacion; // 'Venta' o 'Alquiler'

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operacion_id")
    private Operacion operacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alquiler_id")
    private Alquiler alquiler;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agente_id", nullable = false)
    private Usuario agente;

    @Column(name = "monto_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal montoBase;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal porcentaje;

    @Column(name = "monto_comision", nullable = false, precision = 14, scale = 2)
    private BigDecimal montoComision;

    @Column(nullable = false, length = 3)
    private String moneda = "USD";

    @Column(nullable = false, length = 20)
    private String estado = "Pendiente"; // 'Pendiente', 'Pagada', 'Cancelada'

    @Column(name = "fecha_calculo", nullable = false)
    private LocalDate fechaCalculo;

    @Column(name = "fecha_pago")
    private LocalDate fechaPago;

    @Column(name = "creado_en", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    public Comision() {}

    public Comision(
            String tipoOperacion,
            Operacion operacion,
            Alquiler alquiler,
            Usuario agente,
            BigDecimal montoBase,
            BigDecimal porcentaje,
            BigDecimal montoComision,
            String moneda,
            String estado,
            LocalDate fechaCalculo
    ) {
        this.tipoOperacion = tipoOperacion;
        this.operacion = operacion;
        this.alquiler = alquiler;
        this.agente = agente;
        this.montoBase = montoBase;
        this.porcentaje = porcentaje;
        this.montoComision = montoComision;
        this.moneda = (moneda != null && !moneda.isBlank()) ? moneda : "USD";
        this.estado = (estado != null && !estado.isBlank()) ? estado : "Pendiente";
        this.fechaCalculo = (fechaCalculo != null) ? fechaCalculo : LocalDate.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTipoOperacion() {
        return tipoOperacion;
    }

    public void setTipoOperacion(String tipoOperacion) {
        this.tipoOperacion = tipoOperacion;
    }

    public Operacion getOperacion() {
        return operacion;
    }

    public void setOperacion(Operacion operacion) {
        this.operacion = operacion;
    }

    public Alquiler getAlquiler() {
        return alquiler;
    }

    public void setAlquiler(Alquiler alquiler) {
        this.alquiler = alquiler;
    }

    public Usuario getAgente() {
        return agente;
    }

    public void setAgente(Usuario agente) {
        this.agente = agente;
    }

    public BigDecimal getMontoBase() {
        return montoBase;
    }

    public void setMontoBase(BigDecimal montoBase) {
        this.montoBase = montoBase;
    }

    public BigDecimal getPorcentaje() {
        return porcentaje;
    }

    public void setPorcentaje(BigDecimal porcentaje) {
        this.porcentaje = porcentaje;
    }

    public BigDecimal getMontoComision() {
        return montoComision;
    }

    public void setMontoComision(BigDecimal montoComision) {
        this.montoComision = montoComision;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDate getFechaCalculo() {
        return fechaCalculo;
    }

    public void setFechaCalculo(LocalDate fechaCalculo) {
        this.fechaCalculo = fechaCalculo;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }
}
