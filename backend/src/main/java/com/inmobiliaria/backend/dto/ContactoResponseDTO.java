package com.inmobiliaria.backend.dto;

import com.inmobiliaria.backend.model.Contacto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ContactoResponseDTO {

    private Integer id;
    private String tipo;
    private String mensaje;
    private String estado;
    private LocalDateTime creadoEn;

    // Cliente info
    private Integer clienteId;
    private String clienteNombre;
    private String clienteApellido;
    private String clienteNombreCompleto;
    private String clienteEmail;
    private String clienteTelefono;

    // Propiedad info (optional)
    private Integer propiedadId;
    private String propiedadTitulo;
    private BigDecimal propiedadPrecio;
    private String propiedadMoneda;

    // Agente info (optional)
    private Integer agenteId;
    private String agenteNombre;
    private String agenteEmail;

    // Seguimientos
    private Integer seguimientosCount;
    private List<SeguimientoResponseDTO> seguimientos;

    public ContactoResponseDTO() {}

    public ContactoResponseDTO(Contacto contacto) {
        if (contacto != null) {
            this.id = contacto.getId();
            this.tipo = contacto.getTipo();
            this.mensaje = contacto.getMensaje();
            this.estado = contacto.getEstado();
            this.creadoEn = contacto.getCreadoEn();

            if (contacto.getCliente() != null) {
                this.clienteId = contacto.getCliente().getId();
                this.clienteNombre = contacto.getCliente().getNombre();
                this.clienteApellido = contacto.getCliente().getApellido();
                String ape = (contacto.getCliente().getApellido() != null && !contacto.getCliente().getApellido().isBlank())
                        ? " " + contacto.getCliente().getApellido().trim() : "";
                this.clienteNombreCompleto = (contacto.getCliente().getNombre() != null ? contacto.getCliente().getNombre().trim() : "") + ape;
                this.clienteEmail = contacto.getCliente().getEmail();
                this.clienteTelefono = contacto.getCliente().getTelefono();
            }

            if (contacto.getPropiedad() != null) {
                this.propiedadId = contacto.getPropiedad().getId();
                this.propiedadTitulo = contacto.getPropiedad().getTitulo();
                this.propiedadPrecio = contacto.getPropiedad().getPrecio();
                this.propiedadMoneda = contacto.getPropiedad().getMoneda();
            }

            if (contacto.getAgente() != null) {
                this.agenteId = contacto.getAgente().getId();
                this.agenteNombre = contacto.getAgente().getNombre();
                this.agenteEmail = contacto.getAgente().getEmail();
            }
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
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

    public String getClienteApellido() {
        return clienteApellido;
    }

    public void setClienteApellido(String clienteApellido) {
        this.clienteApellido = clienteApellido;
    }

    public String getClienteNombreCompleto() {
        return clienteNombreCompleto;
    }

    public void setClienteNombreCompleto(String clienteNombreCompleto) {
        this.clienteNombreCompleto = clienteNombreCompleto;
    }

    public String getClienteEmail() {
        return clienteEmail;
    }

    public void setClienteEmail(String clienteEmail) {
        this.clienteEmail = clienteEmail;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public void setClienteTelefono(String clienteTelefono) {
        this.clienteTelefono = clienteTelefono;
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

    public BigDecimal getPropiedadPrecio() {
        return propiedadPrecio;
    }

    public void setPropiedadPrecio(BigDecimal propiedadPrecio) {
        this.propiedadPrecio = propiedadPrecio;
    }

    public String getPropiedadMoneda() {
        return propiedadMoneda;
    }

    public void setPropiedadMoneda(String propiedadMoneda) {
        this.propiedadMoneda = propiedadMoneda;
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

    public String getAgenteEmail() {
        return agenteEmail;
    }

    public void setAgenteEmail(String agenteEmail) {
        this.agenteEmail = agenteEmail;
    }

    public Integer getSeguimientosCount() {
        return seguimientosCount;
    }

    public void setSeguimientosCount(Integer seguimientosCount) {
        this.seguimientosCount = seguimientosCount;
    }

    public List<SeguimientoResponseDTO> getSeguimientos() {
        return seguimientos;
    }

    public void setSeguimientos(List<SeguimientoResponseDTO> seguimientos) {
        this.seguimientos = seguimientos;
    }
}
