package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.*;
import com.inmobiliaria.backend.model.*;
import com.inmobiliaria.backend.service.ComisionService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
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
@RequestMapping("/api/comisiones")
public class ComisionController {

    private final ComisionService comisionService;

    public ComisionController(ComisionService comisionService) {
        this.comisionService = comisionService;
    }

    /**
     * Listado paginado de comisiones con filtros dinámicos.
     * ADMIN: visualiza todas o filtra por cualquier agente.
     * AGENTE: visualiza exclusivamente sus propias comisiones.
     */
    @GetMapping
    public ResponseEntity<Page<ComisionResponseDTO>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String tipoOperacion,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String moneda,
            @RequestParam(required = false) Integer agenteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCalculoDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCalculoHasta,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaPagoDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaPagoHasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();

        Specification<Comision> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (tipoOperacion != null && !tipoOperacion.isBlank()) {
                predicates.add(cb.equal(root.get("tipoOperacion"), tipoOperacion.trim()));
            }

            if (estado != null && !estado.isBlank()) {
                predicates.add(cb.equal(root.get("estado"), estado.trim()));
            }

            if (moneda != null && !moneda.isBlank()) {
                predicates.add(cb.equal(root.get("moneda"), moneda.trim().toUpperCase()));
            }

            if (agenteId != null && !"AGENTE".equalsIgnoreCase(usuario.getRol())) {
                predicates.add(cb.equal(root.get("agente").get("id"), agenteId));
            }

            if (fechaCalculoDesde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaCalculo"), fechaCalculoDesde));
            }

            if (fechaCalculoHasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaCalculo"), fechaCalculoHasta));
            }

            if (fechaPagoDesde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaPago"), fechaPagoDesde));
            }

            if (fechaPagoHasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaPago"), fechaPagoHasta));
            }

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";

                Join<Comision, Usuario> agJoin = root.join("agente", JoinType.LEFT);
                Join<Comision, Operacion> opJoin = root.join("operacion", JoinType.LEFT);
                Join<Comision, Alquiler> alqJoin = root.join("alquiler", JoinType.LEFT);
                Join<Operacion, Propiedad> propOpJoin = opJoin.join("propiedad", JoinType.LEFT);
                Join<Alquiler, Propiedad> propAlqJoin = alqJoin.join("propiedad", JoinType.LEFT);
                Join<Operacion, Cliente> cliOpJoin = opJoin.join("cliente", JoinType.LEFT);
                Join<Alquiler, Cliente> cliAlqJoin = alqJoin.join("cliente", JoinType.LEFT);

                Predicate searchPredicate = cb.or(
                        cb.like(cb.lower(agJoin.get("nombre")), pattern),
                        cb.like(cb.lower(propOpJoin.get("titulo")), pattern),
                        cb.like(cb.lower(propAlqJoin.get("titulo")), pattern),
                        cb.like(cb.lower(cliOpJoin.get("nombre")), pattern),
                        cb.like(cb.lower(cliOpJoin.get("apellido")), pattern),
                        cb.like(cb.lower(cliAlqJoin.get("nombre")), pattern),
                        cb.like(cb.lower(cliAlqJoin.get("apellido")), pattern)
                );
                predicates.add(searchPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size), sort);

        return ResponseEntity.ok(comisionService.listarComisiones(spec, pageable, usuario));
    }

    /**
     * Retorna el detalle de una comisión por su ID.
     * ADMIN: puede consultar cualquier comisión.
     * AGENTE: solo puede consultar sus propias comisiones.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ComisionResponseDTO> obtenerPorId(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(comisionService.obtenerPorId(id, usuario));
    }

    /**
     * Retorna el resumen financiero de comisiones segregado por moneda (USD y PEN).
     */
    @GetMapping("/resumen")
    public ResponseEntity<ComisionResumenDTO> obtenerResumen(
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(comisionService.obtenerResumen(usuario));
    }

    /**
     * Registro manual de una comisión (exclusivo para ADMIN).
     * Solo aplicable para ventas Concretadas o alquileres Activos.
     */
    @PostMapping
    public ResponseEntity<ComisionResponseDTO> crear(
            @Valid @RequestBody ComisionCreateDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        ComisionResponseDTO creada = comisionService.crearComisionManual(dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Registra el pago de una comisión (exclusivo para ADMIN).
     */
    @PatchMapping("/{id}/pagar")
    public ResponseEntity<ComisionResponseDTO> pagar(
            @PathVariable Integer id,
            @RequestBody(required = false) ComisionPagarDTO dto,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(comisionService.pagarComision(id, dto, usuario));
    }

    /**
     * Cancela una comisión pendiente (exclusivo para ADMIN).
     */
    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<ComisionResponseDTO> cancelar(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(comisionService.cancelarComision(id, usuario));
    }

    /**
     * Elimina una comisión en estado 'Pendiente' o 'Cancelada' (exclusivo para ADMIN).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        comisionService.eliminarComision(id, usuario);
        return ResponseEntity.noContent().build();
    }
}
