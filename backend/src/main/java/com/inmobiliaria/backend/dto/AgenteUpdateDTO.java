package com.inmobiliaria.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos editables de un usuario desde el panel de administración.
 * El rol no se modifica aquí. La contraseña es opcional: si se envía, se reemplaza.
 */
public class AgenteUpdateDTO {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres")
    @Pattern(regexp = "^[^<>]*$", message = "El nombre no puede contener etiquetas HTML ni scripts")
    private String nombre;

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Formato de correo electrónico inválido")
    @Size(max = 150, message = "El correo no debe exceder 150 caracteres")
    @Pattern(regexp = "^[^<>]*$", message = "El correo no puede contener etiquetas HTML ni scripts")
    private String email;

    @Pattern(regexp = "^[0-9+() -]*$", message = "Formato de teléfono inválido")
    private String telefono;

    @Size(max = 80, message = "El cargo no debe exceder 80 caracteres")
    @Pattern(regexp = "^[^<>]*$", message = "El cargo no puede contener etiquetas HTML ni scripts")
    private String cargo;

    /** Opcional: nueva contraseña (vacía o ausente = no se cambia). */
    @Size(max = 100, message = "La contraseña no debe exceder 100 caracteres")
    @Pattern(regexp = "^[^<>]*$", message = "La contraseña no puede contener etiquetas HTML ni scripts")
    private String password;

    public AgenteUpdateDTO() {}

    public AgenteUpdateDTO(String nombre, String email, String telefono, String cargo, String password) {
        this.nombre = nombre;
        this.email = email;
        this.telefono = telefono;
        this.cargo = cargo;
        this.password = password;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
