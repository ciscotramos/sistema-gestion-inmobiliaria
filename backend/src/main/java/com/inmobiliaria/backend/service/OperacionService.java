package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.OperacionCreateDTO;
import com.inmobiliaria.backend.dto.OperacionEstadoDTO;
import com.inmobiliaria.backend.dto.OperacionResponseDTO;
import com.inmobiliaria.backend.dto.OperacionUpdateDTO;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.Cliente;
import com.inmobiliaria.backend.model.Operacion;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.ClienteRepository;
import com.inmobiliaria.backend.repository.ComisionRepository;
import com.inmobiliaria.backend.repository.OperacionRepository;
import com.inmobiliaria.backend.repository.PropiedadRepository;
import com.inmobiliaria.backend.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class OperacionService {

    private static final Logger log = LoggerFactory.getLogger(OperacionService.class);

    private static final Set<String> ESTADOS_PERMITIDOS = Set.of(
            "En negociación", "Reservada", "Concretada", "Cancelada"
    );

    private final OperacionRepository operacionRepository;
    private final PropiedadRepository propiedadRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ComisionRepository comisionRepository;
    private final ComisionService comisionService;

    public OperacionService(
            OperacionRepository operacionRepository,
            PropiedadRepository propiedadRepository,
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository,
            ComisionRepository comisionRepository,
            ComisionService comisionService
    ) {
        this.operacionRepository = operacionRepository;
        this.propiedadRepository = propiedadRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.comisionRepository = comisionRepository;
        this.comisionService = comisionService;
    }

    /**
     * Lista operaciones paginadas con especificación dinámica y aislamiento Anti-IDOR.
     */
    @Transactional(readOnly = true)
    public Page<OperacionResponseDTO> listarOperaciones(Specification<Operacion> spec, Pageable pageable, Usuario usuarioActual) {
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            Specification<Operacion> agenteSpec = (root, query, cb) ->
                    cb.equal(root.get("agente").get("id"), usuarioActual.getId());
            spec = (spec == null) ? agenteSpec : spec.and(agenteSpec);
        }
        return operacionRepository.findAll(spec, pageable).map(OperacionResponseDTO::new);
    }

    /**
     * Obtiene el detalle de una operación validando permisos de acceso (Anti-IDOR).
     */
    @Transactional(readOnly = true)
    public OperacionResponseDTO obtenerPorId(Integer id, Usuario usuarioActual) {
        Operacion operacion = operacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Operación no encontrada con ID: " + id));

        validarAcceso(operacion, usuarioActual);

        return new OperacionResponseDTO(operacion);
    }

    /**
     * Registra una nueva operación de venta de manera transaccional sobre el Master.
     * Aplica bloqueo pesimista en la propiedad para evitar reservas simultáneas incompatibles.
     */
    @Transactional
    public OperacionResponseDTO crearOperacion(OperacionCreateDTO dto, Usuario usuarioActual) {
        log.info("Creando nueva operación comercial: clienteId={}, propiedadId={}, usuario={}",
                dto.getClienteId(), dto.getPropiedadId(), usuarioActual.getEmail());

        // 1. Validar Cliente
        Cliente cliente = clienteRepository.findById(dto.getClienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + dto.getClienteId()));

        // 2. Bloquear y validar Propiedad
        Propiedad propiedad = propiedadRepository.findByIdWithLock(dto.getPropiedadId())
                .orElseThrow(() -> new ResourceNotFoundException("Propiedad no encontrada con ID: " + dto.getPropiedadId()));

        if (!"Venta".equalsIgnoreCase(propiedad.getOperacion())) {
            throw new IllegalArgumentException("La propiedad ID=" + propiedad.getId() +
                    " está configurada para '" + propiedad.getOperacion() + "', no para Venta.");
        }

        if (Boolean.FALSE.equals(propiedad.getActivo()) || "Inactivo".equalsIgnoreCase(propiedad.getEstado())) {
            throw new IllegalStateException("La propiedad ID=" + propiedad.getId() + " no se encuentra activa en el catálogo.");
        }

        if ("Vendido".equalsIgnoreCase(propiedad.getEstado()) || "Alquilado".equalsIgnoreCase(propiedad.getEstado())) {
            throw new IllegalStateException("No es posible registrar operaciones sobre una propiedad con estado '" +
                    propiedad.getEstado() + "'.");
        }

        // 3. Resolver Agente Responsable y control Anti-IDOR
        Usuario agente;
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            if (propiedad.getAgente() == null || !propiedad.getAgente().getId().equals(usuarioActual.getId())) {
                throw new AccessDeniedException("Acceso denegado: solo puede registrar operaciones en propiedades asignadas a usted.");
            }
            agente = usuarioActual;
        } else {
            // ADMIN puede asignar un agente específico o heredar el de la propiedad
            if (dto.getAgenteId() != null) {
                agente = usuarioRepository.findById(dto.getAgenteId())
                        .orElseThrow(() -> new ResourceNotFoundException("Agente no encontrado con ID: " + dto.getAgenteId()));
            } else {
                agente = propiedad.getAgente();
            }
        }

        // 4. Determinar estado inicial
        String estadoInicial = (dto.getEstado() != null && !dto.getEstado().isBlank())
                ? dto.getEstado().trim() : "En negociación";

        if (!ESTADOS_PERMITIDOS.contains(estadoInicial)) {
            throw new IllegalArgumentException("Estado no permitido. Valores válidos: " + ESTADOS_PERMITIDOS);
        }

        // 5. Validar incompatibilidad de reservas previas
        if ("Reservada".equalsIgnoreCase(estadoInicial) || "Concretada".equalsIgnoreCase(estadoInicial)) {
            boolean tieneOperacionIncompatible = operacionRepository.existsByPropiedadIdAndEstadoIn(
                    propiedad.getId(), List.of("Reservada", "Concretada")
            );
            if (tieneOperacionIncompatible) {
                throw new IllegalStateException("La propiedad ID=" + propiedad.getId() +
                        " ya cuenta con una operación activa en estado 'Reservada' o 'Concretada'.");
            }
        }

        // 6. Moneda y Fecha
        String moneda = (dto.getMoneda() != null && !dto.getMoneda().isBlank())
                ? dto.getMoneda().trim().toUpperCase() : propiedad.getMoneda();
        LocalDate fecha = (dto.getFecha() != null) ? dto.getFecha() : LocalDate.now();

        // 7. Instanciar y persistir Operacion
        Operacion operacion = new Operacion(
                cliente,
                propiedad,
                agente,
                "Venta",
                dto.getMonto(),
                moneda,
                fecha,
                estadoInicial,
                dto.getObservaciones()
        );

        operacion = operacionRepository.save(operacion);

        // 8. Sincronizar estado de la propiedad
        sincronizarEstadoPropiedad(propiedad, estadoInicial);
        propiedadRepository.save(propiedad);

        // 9. Generar comisión automática si se crea directamente en estado 'Concretada'
        if ("Concretada".equalsIgnoreCase(estadoInicial)) {
            comisionService.generarComisionVentaAutomatica(operacion);
        }

        log.info("Operación registrada exitosamente con ID={} en estado '{}'", operacion.getId(), estadoInicial);
        return new OperacionResponseDTO(operacion);
    }

    /**
     * Actualiza datos generales de una operación existente con validación Anti-IDOR.
     */
    @Transactional
    public OperacionResponseDTO actualizarOperacion(Integer id, OperacionUpdateDTO dto, Usuario usuarioActual) {
        Operacion operacion = operacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Operación no encontrada con ID: " + id));

        validarAcceso(operacion, usuarioActual);

        if (dto.getClienteId() != null) {
            Cliente cliente = clienteRepository.findById(dto.getClienteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + dto.getClienteId()));
            operacion.setCliente(cliente);
        }

        if (dto.getMonto() != null) {
            operacion.setMonto(dto.getMonto());
        }

        if (dto.getMoneda() != null && !dto.getMoneda().isBlank()) {
            operacion.setMoneda(dto.getMoneda().trim().toUpperCase());
        }

        if (dto.getFecha() != null) {
            operacion.setFecha(dto.getFecha());
        }

        if (dto.getObservaciones() != null) {
            operacion.setObservaciones(dto.getObservaciones());
        }

        // Reasignación de agente solo permitida para ADMIN
        if (dto.getAgenteId() != null) {
            if (!"ADMIN".equalsIgnoreCase(usuarioActual.getRol())) {
                throw new AccessDeniedException("Solo un administrador puede reasignar el agente de una operación.");
            }
            Usuario nuevoAgente = usuarioRepository.findById(dto.getAgenteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Agente no encontrado con ID: " + dto.getAgenteId()));
            operacion.setAgente(nuevoAgente);
        }

        operacion = operacionRepository.save(operacion);
        return new OperacionResponseDTO(operacion);
    }

    /**
     * Transiciona el estado de la operación y sincroniza el estado de la propiedad asociada.
     */
    @Transactional
    public OperacionResponseDTO cambiarEstado(Integer id, OperacionEstadoDTO dto, Usuario usuarioActual) {
        Operacion operacion = operacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Operación no encontrada con ID: " + id));

        validarAcceso(operacion, usuarioActual);

        String nuevoEstado = dto.getEstado().trim();
        if (!ESTADOS_PERMITIDOS.contains(nuevoEstado)) {
            throw new IllegalArgumentException("Estado no permitido. Valores válidos: " + ESTADOS_PERMITIDOS);
        }

        String estadoAnterior = operacion.getEstado();
        if (estadoAnterior.equalsIgnoreCase(nuevoEstado)) {
            return new OperacionResponseDTO(operacion);
        }

        // Bloquear propiedad para garantizar atomicidad
        final Integer propId = operacion.getPropiedad().getId();
        Propiedad propiedad = propiedadRepository.findByIdWithLock(propId)
                .orElseThrow(() -> new ResourceNotFoundException("Propiedad no encontrada con ID: " + propId));

        // Validar que no haya colisión al pasar a Reservada o Concretada
        if ("Reservada".equalsIgnoreCase(nuevoEstado) || "Concretada".equalsIgnoreCase(nuevoEstado)) {
            boolean colision = operacionRepository.existsByPropiedadIdAndEstadoInAndIdNot(
                    propiedad.getId(), List.of("Reservada", "Concretada"), operacion.getId()
            );
            if (colision) {
                throw new IllegalStateException("La propiedad ya cuenta con otra operación en estado 'Reservada' o 'Concretada'.");
            }
        }

        operacion.setEstado(nuevoEstado);
        if (dto.getObservaciones() != null && !dto.getObservaciones().isBlank()) {
            operacion.setObservaciones(dto.getObservaciones());
        }
        operacion = operacionRepository.save(operacion);

        // Sincronizar estado de la propiedad según transición
        if ("Reservada".equalsIgnoreCase(nuevoEstado)) {
            propiedad.setEstado("Reservado");
        } else if ("Concretada".equalsIgnoreCase(nuevoEstado)) {
            propiedad.setEstado("Vendido");
        } else if ("Cancelada".equalsIgnoreCase(nuevoEstado)) {
            // Si la propiedad estaba Reservada por esta operación, vuelve a Disponible
            if ("Reservado".equalsIgnoreCase(propiedad.getEstado())) {
                boolean hayOtrasReservas = operacionRepository.existsByPropiedadIdAndEstadoInAndIdNot(
                        propiedad.getId(), List.of("Reservada"), operacion.getId()
                );
                if (!hayOtrasReservas) {
                    propiedad.setEstado("Disponible");
                }
            }
        }
        propiedadRepository.save(propiedad);

        // Integración con módulo de Comisiones
        if ("Concretada".equalsIgnoreCase(nuevoEstado) && !"Concretada".equalsIgnoreCase(estadoAnterior)) {
            comisionService.generarComisionVentaAutomatica(operacion);
        } else if ("Cancelada".equalsIgnoreCase(nuevoEstado)) {
            comisionService.manejarCancelacionOperacion(operacion.getId());
        }

        log.info("Operación ID={} transicionó de '{}' a '{}' por usuario ID={}",
                operacion.getId(), estadoAnterior, nuevoEstado, usuarioActual.getId());

        return new OperacionResponseDTO(operacion);
    }

    /**
     * Eliminación de una operación (exclusivo para ADMIN).
     * Respeta la integridad referencial de comisiones asociadas.
     */
    @Transactional
    public void eliminarOperacion(Integer id, Usuario usuarioActual) {
        if (!"ADMIN".equalsIgnoreCase(usuarioActual.getRol())) {
            throw new AccessDeniedException("Solo un administrador puede eliminar operaciones.");
        }

        Operacion operacion = operacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Operación no encontrada con ID: " + id));

        // Validar si existe comisión vinculada antes de eliminar
        if (comisionRepository.existsByOperacionId(id)) {
            throw new IllegalStateException("No se puede eliminar la operación ID=" + id +
                    " porque cuenta con una comisión asociada. Cancele o elimine la comisión previamente.");
        }

        // Si la propiedad estaba Reservada por esta operación, revertir a Disponible
        Propiedad propiedad = operacion.getPropiedad();
        if (propiedad != null && "Reservada".equalsIgnoreCase(operacion.getEstado())
                && "Reservado".equalsIgnoreCase(propiedad.getEstado())) {
            propiedad.setEstado("Disponible");
            propiedadRepository.save(propiedad);
        }

        operacionRepository.delete(operacion);
        log.info("Operación ID={} eliminada por administrador ID={}", id, usuarioActual.getId());
    }

    private void sincronizarEstadoPropiedad(Propiedad propiedad, String estadoOperacion) {
        if ("Reservada".equalsIgnoreCase(estadoOperacion)) {
            propiedad.setEstado("Reservado");
        } else if ("Concretada".equalsIgnoreCase(estadoOperacion)) {
            propiedad.setEstado("Vendido");
        }
    }

    private void validarAcceso(Operacion operacion, Usuario usuarioActual) {
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            if (operacion.getAgente() == null || !operacion.getAgente().getId().equals(usuarioActual.getId())) {
                throw new AccessDeniedException("Acceso denegado: no cuenta con permisos para acceder a esta operación.");
            }
        }
    }
}
