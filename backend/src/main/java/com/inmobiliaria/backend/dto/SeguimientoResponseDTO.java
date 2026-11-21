package com.inmobiliaria.backend.dto;

import com.inmobiliaria.backend.model.SeguimientoContacto;
import java.time.LocalDateTime;

public class SeguimientoResponseDTO {

    private Integer id;
    private Integer contactoId;
    private Integer agenteId;
    private String agenteNombre;
    private String agenteEmail;
    private String nota;
    private LocalDateTime creadoEn;

    public SeguimientoResponseDTO() {}

    public SeguimientoResponseDTO(SeguimientoContacto seguimiento) {
        if (seguimiento != null) {
            this.id = seguimiento.getId();
            if (seguimiento.getContacto() != null) {
                this.contactoId = seguimiento.getContacto().getId();
            }
            if (seguimiento.getAgente() != null) {
                this.agenteId = seguimiento.getAgente().getId();
                this.agenteNombre = seguimiento.getAgente().getNombre();
                this.agenteEmail = seguimiento.getAgente().getEmail();
            }
            this.nota = seguimiento.getNota();
            this.creadoEn = seguimiento.getCreadoEn();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getContactoId() {
        return contactoId;
    }

    public void setContactoId(Integer contactoId) {
        this.contactoId = contactoId;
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

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }
}
