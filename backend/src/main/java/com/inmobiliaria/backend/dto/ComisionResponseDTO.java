package com.inmobiliaria.backend.dto;

import com.inmobiliaria.backend.model.Comision;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ComisionResponseDTO {

    private Integer id;
    private String tipoOperacion;
    private Integer operacionId;
    private Integer alquilerId;
    private Integer agenteId;
    private String agenteNombre;
    private Integer clienteId;
    private String clienteNombre;
    private Integer propiedadId;
    private String propiedadTitulo;
    private BigDecimal montoBase;
    private BigDecimal porcentaje;
    private BigDecimal montoComision;
    private String moneda;
    private String estado;
    private LocalDate fechaCalculo;
    private LocalDate fechaPago;
    private LocalDateTime creadoEn;

    public ComisionResponseDTO() {}

    public ComisionResponseDTO(Comision comision) {
        if (comision != null) {
            this.id = comision.getId();
            this.tipoOperacion = comision.getTipoOperacion();
            this.montoBase = comision.getMontoBase();
            this.porcentaje = comision.getPorcentaje();
            this.montoComision = comision.getMontoComision();
            this.moneda = comision.getMoneda();
            this.estado = comision.getEstado();
            this.fechaCalculo = comision.getFechaCalculo();
            this.fechaPago = comision.getFechaPago();
            this.creadoEn = comision.getCreadoEn();

            if (comision.getAgente() != null) {
                this.agenteId = comision.getAgente().getId();
                this.agenteNombre = comision.getAgente().getNombre() != null ? comision.getAgente().getNombre() : "";
            }

            if (comision.getOperacion() != null) {
                this.operacionId = comision.getOperacion().getId();
                if (comision.getOperacion().getCliente() != null) {
                    this.clienteId = comision.getOperacion().getCliente().getId();
                    String nom = comision.getOperacion().getCliente().getNombre() != null ? comision.getOperacion().getCliente().getNombre() : "";
                    String ape = comision.getOperacion().getCliente().getApellido() != null ? comision.getOperacion().getCliente().getApellido() : "";
                    this.clienteNombre = (nom + " " + ape).trim();
                }
                if (comision.getOperacion().getPropiedad() != null) {
                    this.propiedadId = comision.getOperacion().getPropiedad().getId();
                    this.propiedadTitulo = comision.getOperacion().getPropiedad().getTitulo();
                }
            } else if (comision.getAlquiler() != null) {
                this.alquilerId = comision.getAlquiler().getId();
                if (comision.getAlquiler().getCliente() != null) {
                    this.clienteId = comision.getAlquiler().getCliente().getId();
                    String nom = comision.getAlquiler().getCliente().getNombre() != null ? comision.getAlquiler().getCliente().getNombre() : "";
                    String ape = comision.getAlquiler().getCliente().getApellido() != null ? comision.getAlquiler().getCliente().getApellido() : "";
                    this.clienteNombre = (nom + " " + ape).trim();
                }
                if (comision.getAlquiler().getPropiedad() != null) {
                    this.propiedadId = comision.getAlquiler().getPropiedad().getId();
                    this.propiedadTitulo = comision.getAlquiler().getPropiedad().getTitulo();
                }
            }
        }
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

    public Integer getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(Integer agenteId) {
        this.agenteId = agenteId;
    }

    public String getAgenteNombre() {
        return agenteNombre;
    }

    public void setAgenteNombre(String agenteNombre) {
        this.agenteNombre = agenteNombre;
    }

    public Integer getClienteId() {
        return clienteId;
    }

    public void setClienteId(Integer clienteId) {
        this.clienteId = clienteId;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public Integer getPropiedadId() {
        return propiedadId;
    }

    public void setPropiedadId(Integer propiedadId) {
        this.propiedadId = propiedadId;
    }

    public String getPropiedadTitulo() {
        return propiedadTitulo;
    }

    public void setPropiedadTitulo(String propiedadTitulo) {
        this.propiedadTitulo = propiedadTitulo;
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

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }
}
