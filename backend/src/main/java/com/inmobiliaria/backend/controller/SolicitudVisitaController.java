package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.SolicitudVisitaEstadoDTO;
import com.inmobiliaria.backend.dto.SolicitudVisitaResponseDTO;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.service.SolicitudVisitaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/visitas")
public class SolicitudVisitaController {

    private final SolicitudVisitaService solicitudVisitaService;

    public SolicitudVisitaController(SolicitudVisitaService solicitudVisitaService) {
        this.solicitudVisitaService = solicitudVisitaService;
    }

    /**
     * Listado paginado de solicitudes de visita con filtros por estado, propiedad, agente y fechas.
     * Acceso: ADMIN (todas) y AGENTE (asignadas + no asignadas).
     */
    @GetMapping
    public ResponseEntity<Page<SolicitudVisitaResponseDTO>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer propiedadId,
            @RequestParam(required = false) Integer agenteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size), sort);

        Page<SolicitudVisitaResponseDTO> resultado = solicitudVisitaService.listarSolicitudes(
                search, estado, propiedadId, agenteId, fechaDesde, fechaHasta, usuario, pageable
        );
        return ResponseEntity.ok(resultado);
    }

    /**
     * Obtiene el detalle de una solicitud de visita por su ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<SolicitudVisitaResponseDTO> obtenerPorId(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(solicitudVisitaService.obtenerPorId(id, usuario));
    }

    /**
     * Actualiza el estado de una solicitud de visita (Pendiente, Confirmada, Realizada, Cancelada, No asistió).
     */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<SolicitudVisitaResponseDTO> actualizarEstado(
            @PathVariable Integer id,
            @Valid @RequestBody SolicitudVisitaEstadoDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(solicitudVisitaService.actualizarEstado(id, dto, usuario));
    }
}
