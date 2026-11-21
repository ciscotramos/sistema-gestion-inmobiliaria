package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.*;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.service.ContactoService;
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

import java.util.List;

@RestController
@RequestMapping("/api/contactos")
public class ContactoController {

    private final ContactoService contactoService;

    public ContactoController(ContactoService contactoService) {
        this.contactoService = contactoService;
    }

    /**
     * Listado paginado de contactos con filtros dinámicos.
     * Acceso: ADMIN (todos) y AGENTE (asignados + no asignados).
     */
    @GetMapping
    public ResponseEntity<Page<ContactoResponseDTO>> listar(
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

        Page<ContactoResponseDTO> resultado = contactoService.listarContactos(
                search, tipo, estado, agenteId, usuario, pageable
        );
        return ResponseEntity.ok(resultado);
    }

    /**
     * Obtiene el detalle de un contacto por su ID junto a sus notas de seguimiento.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ContactoResponseDTO> obtenerPorId(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(contactoService.obtenerPorId(id, usuario));
    }

    /**
     * Actualiza el estado de un contacto (Pendiente, En atención, Atendido, Convertido, No concretado).
     */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<ContactoResponseDTO> actualizarEstado(
            @PathVariable Integer id,
            @Valid @RequestBody ContactoEstadoDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(contactoService.actualizarEstado(id, dto, usuario));
    }

    /**
     * Asigna o reasigna un contacto a un agente.
     * Exclusivo para usuarios con rol ADMIN.
     */
    @PutMapping("/{id}/asignar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContactoResponseDTO> asignarAgente(
            @PathVariable Integer id,
            @Valid @RequestBody ContactoAsignarDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(contactoService.asignarAgente(id, dto, usuario));
    }

    /**
     * Agrega una nota de seguimiento al contacto.
     */
    @PostMapping("/{id}/seguimientos")
    public ResponseEntity<SeguimientoResponseDTO> agregarSeguimiento(
            @PathVariable Integer id,
            @Valid @RequestBody SeguimientoCreateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        SeguimientoResponseDTO creado = contactoService.agregarSeguimiento(id, dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Lista cronológicamente las notas de seguimiento de un contacto.
     */
    @GetMapping("/{id}/seguimientos")
    public ResponseEntity<List<SeguimientoResponseDTO>> listarSeguimientos(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(contactoService.listarSeguimientos(id, usuario));
    }
}
