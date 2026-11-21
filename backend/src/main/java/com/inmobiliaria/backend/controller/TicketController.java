package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.*;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para el módulo de gestión de incidencias ITIL.
 *
 * Base path: /api/tickets
 *
 * Rutas:
 *   GET    /api/tickets                  — Listar tickets (paginado)
 *   GET    /api/tickets/{id}             — Obtener ticket por ID
 *   POST   /api/tickets                  — Crear ticket
 *   PUT    /api/tickets/{id}             — Actualizar ticket (ADMIN)
 *   DELETE /api/tickets/{id}             — Eliminar ticket (ADMIN)
 *   GET    /api/tickets/catalogos/prioridades  — Catálogo de prioridades
 *   GET    /api/tickets/catalogos/estados      — Catálogo de estados
 *
 * La autorización RBAC se gestiona en SecurityConfig y en TicketService.
 * El usuarioReportaId siempre se extrae del JWT (Authentication), nunca del body.
 */
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    // =========================================================
    // CATÁLOGOS (acceso autenticado — cualquier rol)
    // =========================================================

    @GetMapping("/catalogos/prioridades")
    public ResponseEntity<List<PrioridadResponse>> listarPrioridades() {
        return ResponseEntity.ok(ticketService.listarPrioridades());
    }

    @GetMapping("/catalogos/estados")
    public ResponseEntity<List<EstadoTicketResponse>> listarEstados() {
        return ResponseEntity.ok(ticketService.listarEstados());
    }

    // =========================================================
    // TICKETS — LECTURA
    // =========================================================

    /**
     * Listar tickets con paginación.
     * ADMIN ve todos; AGENTE ve solo los suyos.
     */
    @GetMapping
    public ResponseEntity<Page<TicketResponse>> listarTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "creadoEn") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TicketResponse> resultado = ticketService.listarTickets(
                usuario.getRol(), usuario.getId(), pageable
        );
        return ResponseEntity.ok(resultado);
    }

    /** Obtener ticket por ID con validación de acceso según rol. */
    @GetMapping("/{id}")
    public ResponseEntity<TicketResponse> obtenerTicket(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        TicketResponse response = ticketService.obtenerTicket(id, usuario.getRol(), usuario.getId());
        return ResponseEntity.ok(response);
    }

    // =========================================================
    // TICKETS — ESCRITURA
    // =========================================================

    /** Crear un nuevo ticket. El usuario reportante viene del JWT. */
    @PostMapping
    public ResponseEntity<TicketResponse> crearTicket(
            @Valid @RequestBody TicketRequest request,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        TicketResponse creado = ticketService.crearTicket(request, usuario.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /** Actualizar ticket (solo ADMIN puede cambiar estado, asignar, resolver). */
    @PutMapping("/{id}")
    public ResponseEntity<TicketResponse> actualizarTicket(
            @PathVariable Integer id,
            @Valid @RequestBody TicketUpdateRequest request,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        TicketResponse actualizado = ticketService.actualizarTicket(
                id, request, usuario.getRol(), usuario.getId()
        );
        return ResponseEntity.ok(actualizado);
    }

    /** Eliminar ticket (solo ADMIN). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarTicket(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        ticketService.eliminarTicket(id, usuario.getRol());
        return ResponseEntity.noContent().build();
    }
}
