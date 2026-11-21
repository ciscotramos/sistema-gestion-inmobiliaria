package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.ClienteCreateDTO;
import com.inmobiliaria.backend.dto.ClienteResponseDTO;
import com.inmobiliaria.backend.dto.ClienteUpdateDTO;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    /**
     * Listado paginado de clientes con filtros dinámicos.
     * Acceso: ADMIN (todos) y AGENTE (sus clientes + clientes libres).
     */
    @GetMapping
    public ResponseEntity<Page<ClienteResponseDTO>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer agenteId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size), sort);

        Page<ClienteResponseDTO> resultado = clienteService.listarClientes(
                search, tipo, estado, agenteId, usuario, pageable
        );
        return ResponseEntity.ok(resultado);
    }

    /**
     * Obtiene el detalle de un cliente por su ID.
     * Garantía de consistencia Read-Your-Own-Writes vía Master.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponseDTO> obtenerPorId(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(clienteService.obtenerPorId(id, usuario));
    }

    /**
     * Registra un nuevo cliente en el sistema.
     * Acceso: ADMIN y AGENTE.
     */
    @PostMapping
    public ResponseEntity<ClienteResponseDTO> crear(
            @Valid @RequestBody ClienteCreateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        ClienteResponseDTO creado = clienteService.crearCliente(dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Actualiza la información de un cliente.
     * Acceso: ADMIN (todos) y AGENTE (propios o adopción de no asignados).
     */
    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponseDTO> actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody ClienteUpdateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        ClienteResponseDTO actualizado = clienteService.actualizarCliente(id, dto, usuario);
        return ResponseEntity.ok(actualizado);
    }

    /**
     * Desactivación lógica de un cliente (estado = 'Inactivo').
     * Acceso exclusivo: ADMIN.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desactivar(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        clienteService.desactivarCliente(id, usuario);
        return ResponseEntity.noContent().build();
    }
}
