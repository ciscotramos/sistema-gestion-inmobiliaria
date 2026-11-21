package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.*;

public class ContactoPublicCreateDTO {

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

    @NotBlank(message = "El mensaje es obligatorio")
    @Size(min = 5, max = 2000, message = "El mensaje debe tener entre 5 y 2000 caracteres")
    private String mensaje;

    private Integer propiedadId;

    public ContactoPublicCreateDTO() {}

    public ContactoPublicCreateDTO(
            String nombre,
            String apellido,
            String email,
            String telefono,
            String mensaje,
            Integer propiedadId
    ) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.telefono = telefono;
        this.mensaje = mensaje;
        this.propiedadId = propiedadId;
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

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public Integer getPropiedadId() {
        return propiedadId;
    }

    public void setPropiedadId(Integer propiedadId) {
        this.propiedadId = propiedadId;
    }
}
