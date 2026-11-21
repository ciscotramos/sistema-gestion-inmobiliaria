package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.*;

public class ClienteCreateDTO {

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

    @Pattern(
        regexp = "^(Arrendatario|Propietario|Comprador|Interesado)?$",
        message = "El tipo debe ser: Arrendatario, Propietario, Comprador o Interesado"
    )
    private String tipo;

    @Pattern(
        regexp = "^(Registro manual|Contacto desde propiedad|Contacto general|Solicitud de visita)$",
        message = "El origen debe ser: Registro manual, Contacto desde propiedad, Contacto general o Solicitud de visita"
    )
    private String origen = "Registro manual";

    private Integer propiedadInteresId;

    private Integer agenteId;

    @Pattern(regexp = "^(Activo|Inactivo)?$", message = "El estado debe ser: Activo o Inactivo")
    private String estado = "Activo";

    public ClienteCreateDTO() {}

    public ClienteCreateDTO(
            String nombre,
            String apellido,
            String email,
            String telefono,
            String tipo,
            String origen,
            Integer propiedadInteresId,
            Integer agenteId,
            String estado
    ) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.telefono = telefono;
        this.tipo = tipo;
        this.origen = (origen != null && !origen.isBlank()) ? origen : "Registro manual";
        this.propiedadInteresId = propiedadInteresId;
        this.agenteId = agenteId;
        this.estado = (estado != null && !estado.isBlank()) ? estado : "Activo";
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

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public Integer getPropiedadInteresId() {
        return propiedadInteresId;
    }

    public void setPropiedadInteresId(Integer propiedadInteresId) {
        this.propiedadInteresId = propiedadInteresId;
    }

    public Integer getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(Integer agenteId) {
        this.agenteId = agenteId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
