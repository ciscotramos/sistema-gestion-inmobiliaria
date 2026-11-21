package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.AlquilerCreateDTO;
import com.inmobiliaria.backend.dto.AlquilerEstadoDTO;
import com.inmobiliaria.backend.dto.AlquilerResponseDTO;
import com.inmobiliaria.backend.dto.AlquilerUpdateDTO;
import com.inmobiliaria.backend.model.Alquiler;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.service.AlquilerService;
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
@RequestMapping("/api/alquileres")
public class AlquilerController {

    private final AlquilerService alquilerService;

    public AlquilerController(AlquilerService alquilerService) {
        this.alquilerService = alquilerService;
    }

    /**
     * Listado paginado de contratos de alquiler con filtros dinámicos.
     */
    @GetMapping
    public ResponseEntity<Page<AlquilerResponseDTO>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer clienteId,
            @RequestParam(required = false) Integer propiedadId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();

        Specification<Alquiler> spec = (root, query, cb) -> {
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
            if (fechaDesde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaInicio"), fechaDesde));
            }
            if (fechaHasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaFin"), fechaHasta));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate searchPredicate = cb.or(
                        cb.like(cb.lower(root.get("cliente").get("nombre")), pattern),
                        cb.like(cb.lower(root.get("cliente").get("apellido")), pattern),
                        cb.like(cb.lower(root.get("propiedad").get("titulo")), pattern),
                        cb.like(cb.lower(root.get("condiciones")), pattern)
                );
                predicates.add(searchPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size), sort);

        return ResponseEntity.ok(alquilerService.listarAlquileres(spec, pageable, usuario));
    }

    /**
     * Obtiene el detalle de un contrato de alquiler por su ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<AlquilerResponseDTO> obtenerPorId(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(alquilerService.obtenerPorId(id, usuario));
    }

    /**
     * Registra un nuevo contrato de alquiler.
     */
    @PostMapping
    public ResponseEntity<AlquilerResponseDTO> crear(
            @Valid @RequestBody AlquilerCreateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        AlquilerResponseDTO creado = alquilerService.crearAlquiler(dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Actualiza términos generales de un contrato de alquiler.
     */
    @PutMapping("/{id}")
    public ResponseEntity<AlquilerResponseDTO> actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody AlquilerUpdateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(alquilerService.actualizarAlquiler(id, dto, usuario));
    }

    /**
     * Actualiza el estado de un contrato de alquiler (Pendiente, Activo, Finalizado).
     */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<AlquilerResponseDTO> cambiarEstado(
            @PathVariable Integer id,
            @Valid @RequestBody AlquilerEstadoDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(alquilerService.cambiarEstado(id, dto, usuario));
    }

    /**
     * Elimina un contrato de alquiler (exclusivo para ADMIN).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        alquilerService.eliminarAlquiler(id, usuario);
        return ResponseEntity.noContent().build();
    }
}
