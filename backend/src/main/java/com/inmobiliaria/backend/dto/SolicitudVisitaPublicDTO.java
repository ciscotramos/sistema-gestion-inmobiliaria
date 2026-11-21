package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public class SolicitudVisitaPublicDTO {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = "^[^<>]*$", message = "El nombre contiene caracteres no permitidos")
    private String nombre;

    @Size(max = 100, message = "El apellido no debe exceder los 100 caracteres")
    @Pattern(regexp = "^[^<>]*$", message = "El apellido contiene caracteres no permitidos")
    private String apellido;

    @Email(message = "Formato de correo electrónico inválido")
    @Size(max = 150, message = "El correo no debe exceder los 150 caracteres")
    @Pattern(regexp = "^[^<>]*$", message = "El correo contiene caracteres no permitidos")
    private String email;

    @Size(max = 30, message = "El teléfono no debe exceder los 30 caracteres")
    @Pattern(regexp = "^[0-9+() -]*$", message = "Formato de teléfono inválido")
    private String telefono;

    @NotNull(message = "El ID de la propiedad es obligatorio")
    private Integer propiedadId;

    @NotNull(message = "La fecha preferida es obligatoria")
    @FutureOrPresent(message = "La fecha preferida debe ser hoy o una fecha futura")
    private LocalDate fechaPreferida;

    @Size(max = 50, message = "La franja horaria no debe exceder los 50 caracteres")
    private String franjaHoraria;

    @Size(max = 2000, message = "El mensaje adicional no debe exceder los 2000 caracteres")
    private String mensajeAdicional;

    public SolicitudVisitaPublicDTO() {}

    public SolicitudVisitaPublicDTO(
            String nombre,
            String apellido,
            String email,
            String telefono,
            Integer propiedadId,
            LocalDate fechaPreferida,
            String franjaHoraria,
            String mensajeAdicional
    ) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.telefono = telefono;
        this.propiedadId = propiedadId;
        this.fechaPreferida = fechaPreferida;
        this.franjaHoraria = franjaHoraria;
        this.mensajeAdicional = mensajeAdicional;
    }

    @AssertTrue(message = "Debe proporcionar al menos un medio de contacto: correo electrónico o teléfono")
    public boolean isContactoValido() {
        boolean hasEmail = (email != null && !email.isBlank());
        boolean hasTelefono = (telefono != null && !telefono.isBlank());
        return hasEmail || hasTelefono;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public Integer getPropiedadId() {
        return propiedadId;
    }

    public void setPropiedadId(Integer propiedadId) {
        this.propiedadId = propiedadId;
    }

    public LocalDate getFechaPreferida() {
        return fechaPreferida;
    }

    public void setFechaPreferida(LocalDate fechaPreferida) {
        this.fechaPreferida = fechaPreferida;
    }

    public String getFranjaHoraria() {
        return franjaHoraria;
    }

    public void setFranjaHoraria(String franjaHoraria) {
        this.franjaHoraria = franjaHoraria;
    }

    public String getMensajeAdicional() {
        return mensajeAdicional;
    }

    public void setMensajeAdicional(String mensajeAdicional) {
        this.mensajeAdicional = mensajeAdicional;
    }
}
