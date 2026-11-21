package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.*;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.*;
import com.inmobiliaria.backend.repository.*;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio de negocio para la gestión de incidencias ITIL.
 *
 * RBAC:
 *   - ADMIN: lista todos los tickets, crea, actualiza estado, asigna usuario.
 *   - AGENTE: solo ve/crea sus propios tickets; no cambia estado ni asigna.
 *
 * El usuario reportante siempre viene del JWT (nunca del body del request).
 * El SLA se calcula en backend: fechaCreacion + slaHoras de la prioridad.
 */
@Service
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository ticketRepository;
    private final PrioridadRepository prioridadRepository;
    private final EstadoTicketRepository estadoTicketRepository;
    private final UsuarioRepository usuarioRepository;

    public TicketService(
            TicketRepository ticketRepository,
            PrioridadRepository prioridadRepository,
            EstadoTicketRepository estadoTicketRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.ticketRepository = ticketRepository;
        this.prioridadRepository = prioridadRepository;
        this.estadoTicketRepository = estadoTicketRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // =========================================================
    // CATÁLOGOS
    // =========================================================

    /** Lista todas las prioridades (público para formularios). */
    public List<PrioridadResponse> listarPrioridades() {
        return prioridadRepository.findAll(Sort.by("id")).stream()
                .map(p -> new PrioridadResponse(p.getId(), p.getNombre(), p.getDescripcion(), p.getSlaHoras(), p.getColorHex()))
                .collect(Collectors.toList());
    }

    /** Lista todos los estados de ticket ordenados por flujo. */
    public List<EstadoTicketResponse> listarEstados() {
        return estadoTicketRepository.findAll(Sort.by("orden")).stream()
                .map(e -> new EstadoTicketResponse(e.getId(), e.getNombre(), e.getDescripcion(), e.getEsTerminal(), e.getOrden()))
                .collect(Collectors.toList());
    }

    // =========================================================
    // TICKETS — CONSULTAS
    // =========================================================

    /**
     * Listar tickets con paginación.
     * - ADMIN: ve todos los tickets.
     * - AGENTE: ve solo los tickets que él reportó.
     */
    public Page<TicketResponse> listarTickets(String rolUsuario, Integer usuarioId, Pageable pageable) {
        Page<Ticket> pagina;
        if ("ADMIN".equals(rolUsuario)) {
            pagina = ticketRepository.findAll(pageable);
        } else {
            pagina = ticketRepository.findByUsuarioReportaId(usuarioId, pageable);
        }
        return pagina.map(this::toResponse);
    }

    /** Obtener un ticket por ID con validación de acceso. */
    public TicketResponse obtenerTicket(Integer id, String rolUsuario, Integer usuarioId) {
        Ticket ticket = findTicketOrThrow(id);
        validarAcceso(ticket, rolUsuario, usuarioId);
        return toResponse(ticket);
    }

    // =========================================================
    // TICKETS — ESCRITURA
    // =========================================================

    /**
     * Crear un nuevo ticket.
     * El estado inicial siempre es "Abierto" (id=1).
     * La fecha límite SLA se calcula: now() + prioridad.slaHoras.
     */
    @Transactional
    public TicketResponse crearTicket(TicketRequest request, Integer usuarioId) {
        Prioridad prioridad = prioridadRepository.findById(request.getPrioridadId())
                .orElseThrow(() -> new ResourceNotFoundException("Prioridad no encontrada con id: " + request.getPrioridadId()));

        EstadoTicket estadoAbierto = estadoTicketRepository.findByNombreIgnoreCase("Abierto")
                .orElseThrow(() -> new ResourceNotFoundException("Estado 'Abierto' no configurado en la base de datos"));

        Usuario reporta = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + usuarioId));

        Ticket ticket = new Ticket();
        ticket.setCodigo(generarCodigo());
        ticket.setTitulo(request.getTitulo());
        ticket.setDescripcion(request.getDescripcion());
        ticket.setTipoIncidente(request.getTipoIncidente());
        ticket.setPrioridad(prioridad);
        ticket.setEstado(estadoAbierto);
        ticket.setUsuarioReporta(reporta);
        ticket.setFechaLimiteSla(LocalDateTime.now().plusHours(prioridad.getSlaHoras()));

        Ticket guardado = ticketRepository.save(ticket);
        return toResponse(guardado);
    }

    /**
     * Actualizar un ticket (ADMIN únicamente).
     * Permite cambiar: estado, usuario asignado, resolución, título, descripción, prioridad, tipo.
     */
    @Transactional
    public TicketResponse actualizarTicket(Integer id, TicketUpdateRequest request, String rolUsuario, Integer usuarioId) {
        if (!"ADMIN".equals(rolUsuario)) {
            throw new AccessDeniedException("Solo el ADMIN puede actualizar el estado o asignar tickets");
        }

        Ticket ticket = findTicketOrThrow(id);

        if (request.getTitulo() != null && !request.getTitulo().isBlank()) {
            ticket.setTitulo(request.getTitulo());
        }
        if (request.getDescripcion() != null && !request.getDescripcion().isBlank()) {
            ticket.setDescripcion(request.getDescripcion());
        }
        if (request.getTipoIncidente() != null) {
            ticket.setTipoIncidente(request.getTipoIncidente());
        }
        if (request.getPrioridadId() != null) {
            Prioridad p = prioridadRepository.findById(request.getPrioridadId())
                    .orElseThrow(() -> new ResourceNotFoundException("Prioridad no encontrada con id: " + request.getPrioridadId()));
            ticket.setPrioridad(p);
            // Recalcular SLA si cambia la prioridad
            ticket.setFechaLimiteSla(ticket.getCreadoEn() != null
                    ? ticket.getCreadoEn().plusHours(p.getSlaHoras())
                    : LocalDateTime.now().plusHours(p.getSlaHoras()));
        }
        if (request.getEstadoId() != null) {
            EstadoTicket estado = estadoTicketRepository.findById(request.getEstadoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Estado no encontrado con id: " + request.getEstadoId()));
            ticket.setEstado(estado);
        }
        if (request.getUsuarioAsignadoId() != null) {
            Usuario asignado = usuarioRepository.findById(request.getUsuarioAsignadoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario asignado no encontrado con id: " + request.getUsuarioAsignadoId()));
            ticket.setUsuarioAsignado(asignado);
        }
        if (request.getResolucion() != null) {
            ticket.setResolucion(request.getResolucion());
        }

        Ticket actualizado = ticketRepository.save(ticket);
        return toResponse(actualizado);
    }

    /** Eliminar un ticket (ADMIN únicamente). */
    @Transactional
    public void eliminarTicket(Integer id, String rolUsuario) {
        if (!"ADMIN".equals(rolUsuario)) {
            throw new AccessDeniedException("Solo el ADMIN puede eliminar tickets");
        }
        Ticket ticket = findTicketOrThrow(id);
        ticketRepository.delete(ticket);
    }

    // =========================================================
    // HELPERS PRIVADOS
    // =========================================================

    private Ticket findTicketOrThrow(Integer id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado con id: " + id));
    }

    private void validarAcceso(Ticket ticket, String rol, Integer usuarioId) {
        if ("ADMIN".equals(rol)) return; // ADMIN ve todo
        // AGENTE solo puede ver sus propios tickets
        if (!ticket.getUsuarioReporta().getId().equals(usuarioId)) {
            throw new AccessDeniedException("No tienes permisos para acceder a este ticket");
        }
    }

    /**
     * Genera código único INC-AAAA-XXXX.
     * Usa el año actual y el conteo de tickets del año + 1.
     * El UNIQUE constraint en BD previene duplicados en concurrencia.
     */
    private String generarCodigo() {
        int anio = Year.now().getValue();
        String prefijo = "INC-" + anio + "-";
        long cantidad = ticketRepository.contarPorPrefijo(prefijo);
        String codigo = String.format("%s%04d", prefijo, cantidad + 1);
        // Manejar colisión: si ya existe, incrementar
        int intentos = 0;
        while (ticketRepository.existsByCodigo(codigo) && intentos < 100) {
            cantidad++;
            intentos++;
            codigo = String.format("%s%04d", prefijo, cantidad + 1);
        }
        return codigo;
    }

    /** Mapea entidad Ticket → DTO TicketResponse. */
    private TicketResponse toResponse(Ticket t) {
        TicketResponse r = new TicketResponse();
        r.setId(t.getId());
        r.setCodigo(t.getCodigo());
        r.setTitulo(t.getTitulo());
        r.setDescripcion(t.getDescripcion());
        r.setTipoIncidente(t.getTipoIncidente());

        if (t.getPrioridad() != null) {
            r.setPrioridadId(t.getPrioridad().getId());
            r.setPrioridadNombre(t.getPrioridad().getNombre());
            r.setPrioridadColor(t.getPrioridad().getColorHex());
            r.setSlaHoras(t.getPrioridad().getSlaHoras());
        }
        if (t.getEstado() != null) {
            r.setEstadoId(t.getEstado().getId());
            r.setEstadoNombre(t.getEstado().getNombre());
            r.setEstadoTerminal(t.getEstado().getEsTerminal());
        }
        if (t.getUsuarioReporta() != null) {
            r.setUsuarioReportaId(t.getUsuarioReporta().getId());
            r.setUsuarioReportaNombre(t.getUsuarioReporta().getNombre());
        }
        if (t.getUsuarioAsignado() != null) {
            r.setUsuarioAsignadoId(t.getUsuarioAsignado().getId());
            r.setUsuarioAsignadoNombre(t.getUsuarioAsignado().getNombre());
        }
        r.setFechaLimiteSla(t.getFechaLimiteSla());
        r.setResolucion(t.getResolucion());
        r.setCreadoEn(t.getCreadoEn());
        r.setActualizadoEn(t.getActualizadoEn());

        // Calcular si el SLA está vencido (solo para tickets no terminales)
        boolean esTerminal = t.getEstado() != null && Boolean.TRUE.equals(t.getEstado().getEsTerminal());
        if (!esTerminal && t.getFechaLimiteSla() != null) {
            r.setSlaVencido(LocalDateTime.now().isAfter(t.getFechaLimiteSla()));
        } else {
            r.setSlaVencido(false);
        }

        return r;
    }
}
