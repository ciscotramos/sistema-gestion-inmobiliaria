package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.OperacionCreateDTO;
import com.inmobiliaria.backend.dto.OperacionEstadoDTO;
import com.inmobiliaria.backend.dto.OperacionResponseDTO;
import com.inmobiliaria.backend.dto.OperacionUpdateDTO;
import com.inmobiliaria.backend.model.Operacion;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.service.OperacionService;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/operaciones")
public class OperacionController {

    private final OperacionService operacionService;

    public OperacionController(OperacionService operacionService) {
        this.operacionService = operacionService;
    }

    /**
     * Listado paginado de operaciones de venta con filtros dinámicos.
     */
    @GetMapping
    public ResponseEntity<Page<OperacionResponseDTO>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer clienteId,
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

        Specification<Operacion> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (estado != null && !estado.isBlank()) {
                predicates.add(cb.equal(root.get("estado"), estado.trim()));
            }
            if (clienteId != null) {
                predicates.add(cb.equal(root.get("cliente").get("id"), clienteId));
            }
            if (propiedadId != null) {
                predicates.add(cb.equal(root.get("propiedad").get("id"), propiedadId));
            }
            if (agenteId != null && !"AGENTE".equalsIgnoreCase(usuario.getRol())) {
                predicates.add(cb.equal(root.get("agente").get("id"), agenteId));
            }
            if (fechaDesde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), fechaDesde));
            }
            if (fechaHasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fecha"), fechaHasta));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate searchPredicate = cb.or(
                        cb.like(cb.lower(root.get("cliente").get("nombre")), pattern),
                        cb.like(cb.lower(root.get("cliente").get("apellido")), pattern),
                        cb.like(cb.lower(root.get("propiedad").get("titulo")), pattern),
                        cb.like(cb.lower(root.get("observaciones")), pattern)
                );
                predicates.add(searchPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size), sort);

        return ResponseEntity.ok(operacionService.listarOperaciones(spec, pageable, usuario));
    }

    /**
     * Obtiene el detalle de una operación por su ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<OperacionResponseDTO> obtenerPorId(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(operacionService.obtenerPorId(id, usuario));
    }

    /**
     * Registra una nueva operación de venta.
     */
    @PostMapping
    public ResponseEntity<OperacionResponseDTO> crear(
            @Valid @RequestBody OperacionCreateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        OperacionResponseDTO creada = operacionService.crearOperacion(dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Actualiza datos generales de una operación.
     */
    @PutMapping("/{id}")
    public ResponseEntity<OperacionResponseDTO> actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody OperacionUpdateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(operacionService.actualizarOperacion(id, dto, usuario));
    }

    /**
     * Actualiza el estado de una operación (En negociación, Reservada, Concretada, Cancelada).
     */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<OperacionResponseDTO> cambiarEstado(
            @PathVariable Integer id,
            @Valid @RequestBody OperacionEstadoDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(operacionService.cambiarEstado(id, dto, usuario));
    }

    /**
     * Elimina una operación (exclusivo para ADMIN).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        operacionService.eliminarOperacion(id, usuario);
        return ResponseEntity.noContent().build();
    }
}
