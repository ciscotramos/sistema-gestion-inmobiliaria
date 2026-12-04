package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.AgenteCreateDTO;
import com.inmobiliaria.backend.dto.AgenteEstadoDTO;
import com.inmobiliaria.backend.dto.AgenteUpdateDTO;
import com.inmobiliaria.backend.dto.AgenteResponseDTO;
import com.inmobiliaria.backend.exception.EmailAlreadyExistsException;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registra un nuevo agente en el sistema con rol AGENTE.
     */
    @PostMapping("/agentes")
    public ResponseEntity<AgenteResponseDTO> crearAgente(@Valid @RequestBody AgenteCreateDTO dto) {
        String email = dto.getEmail().trim().toLowerCase();

        if (usuarioRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("El correo " + email + " ya se encuentra registrado.");
        }

        Usuario nuevoAgente = new Usuario(
                dto.getNombre().trim(),
                email,
                passwordEncoder.encode(dto.getPassword()),
                "AGENTE",
                dto.getTelefono(),
                dto.getCargo()
        );

        Usuario guardado = usuarioRepository.save(nuevoAgente);

        return ResponseEntity.status(HttpStatus.CREATED).body(new AgenteResponseDTO(guardado));
    }

    /**
     * Lista todos los usuarios registrados en el sistema.
     */
    @GetMapping("/agentes")
    public ResponseEntity<List<AgenteResponseDTO>> listarAgentes() {
        List<AgenteResponseDTO> lista = usuarioRepository.findAll().stream()
                .map(AgenteResponseDTO::new)
                .toList();
        return ResponseEntity.ok(lista);
    }

    /**
     * Actualiza los datos de un usuario (nombre, correo, teléfono, cargo y, opcionalmente,
     * la contraseña). El rol no cambia.
     */
    @PutMapping("/agentes/{id}")
    @Transactional
    public ResponseEntity<AgenteResponseDTO> actualizarAgente(
            @PathVariable Integer id,
            @Valid @RequestBody AgenteUpdateDTO dto
    ) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        String email = dto.getEmail().trim().toLowerCase();
        if (!email.equalsIgnoreCase(usuario.getEmail()) && usuarioRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("El correo " + email + " ya se encuentra registrado.");
        }

        usuario.setNombre(dto.getNombre().trim());
        usuario.setEmail(email);
        usuario.setTelefono(dto.getTelefono() != null && !dto.getTelefono().isBlank() ? dto.getTelefono().trim() : null);
        if (dto.getCargo() != null && !dto.getCargo().isBlank()) {
            usuario.setCargo(dto.getCargo().trim());
        }
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            if (dto.getPassword().length() < 6) {
                throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres");
            }
            usuario.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        }

        return ResponseEntity.ok(new AgenteResponseDTO(usuarioRepository.save(usuario)));
    }

    /**
     * Activa o desactiva un usuario. Es una baja lógica: el usuario conserva su historial
     * (propiedades, operaciones, comisiones) y un usuario Inactivo no puede iniciar sesión.
     * Un administrador no puede desactivar su propia cuenta.
     */
    @PatchMapping("/agentes/{id}/estado")
    @Transactional
    public ResponseEntity<AgenteResponseDTO> cambiarEstadoAgente(
            @PathVariable Integer id,
            @Valid @RequestBody AgenteEstadoDTO dto,
            @AuthenticationPrincipal Usuario usuarioActual
    ) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        if ("Inactivo".equals(dto.getEstado()) && usuarioActual != null && usuario.getId().equals(usuarioActual.getId())) {
            throw new IllegalStateException("No puede desactivar su propia cuenta de administrador.");
        }

        usuario.setEstado(dto.getEstado());
        return ResponseEntity.ok(new AgenteResponseDTO(usuarioRepository.save(usuario)));
    }
}
