package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.AlquilerCreateDTO;
import com.inmobiliaria.backend.dto.AlquilerEstadoDTO;
import com.inmobiliaria.backend.dto.AlquilerResponseDTO;
import com.inmobiliaria.backend.dto.AlquilerUpdateDTO;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.Alquiler;
import com.inmobiliaria.backend.model.Cliente;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.AlquilerRepository;
import com.inmobiliaria.backend.repository.ClienteRepository;
import com.inmobiliaria.backend.repository.ComisionRepository;
import com.inmobiliaria.backend.repository.PropiedadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class AlquilerService {

    private static final Logger log = LoggerFactory.getLogger(AlquilerService.class);

    private static final Set<String> ESTADOS_PERMITIDOS = Set.of(
            "Activo", "Finalizado", "Pendiente"
    );

    private final AlquilerRepository alquilerRepository;
    private final PropiedadRepository propiedadRepository;
    private final ClienteRepository clienteRepository;
    private final ComisionRepository comisionRepository;
    private final ComisionService comisionService;

    public AlquilerService(
            AlquilerRepository alquilerRepository,
            PropiedadRepository propiedadRepository,
            ClienteRepository clienteRepository,
            ComisionRepository comisionRepository,
            ComisionService comisionService
    ) {
        this.alquilerRepository = alquilerRepository;
        this.propiedadRepository = propiedadRepository;
        this.clienteRepository = clienteRepository;
        this.comisionRepository = comisionRepository;
        this.comisionService = comisionService;
    }

    /**
     * Lista contratos de alquiler paginados con filtro dinámico y aislamiento Anti-IDOR.
     */
    @Transactional(readOnly = true)
    public Page<AlquilerResponseDTO> listarAlquileres(Specification<Alquiler> spec, Pageable pageable, Usuario usuarioActual) {
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            Specification<Alquiler> agenteSpec = (root, query, cb) ->
                    cb.equal(root.get("propiedad").get("agente").get("id"), usuarioActual.getId());
            spec = (spec == null) ? agenteSpec : spec.and(agenteSpec);
        }
        return alquilerRepository.findAll(spec, pageable).map(AlquilerResponseDTO::new);
    }

    /**
     * Detalle de un contrato de alquiler validando permisos Anti-IDOR.
     */
    @Transactional(readOnly = true)
    public AlquilerResponseDTO obtenerPorId(Integer id, Usuario usuarioActual) {
        Alquiler alquiler = alquilerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alquiler no encontrado con ID: " + id));

        validarAcceso(alquiler, usuarioActual);

        return new AlquilerResponseDTO(alquiler);
    }

    /**
     * Registra un nuevo contrato de alquiler de forma transaccional sobre el Master.
     * Bloquea pesimistamente la propiedad para evitar superposición concurrente de contratos.
     */
    @Transactional
    public AlquilerResponseDTO crearAlquiler(AlquilerCreateDTO dto, Usuario usuarioActual) {
        log.info("Creando nuevo contrato de alquiler: clienteId={}, propiedadId={}, usuario={}",
                dto.getClienteId(), dto.getPropiedadId(), usuarioActual.getEmail());

        // 1. Validar fechas
        if (dto.getFechaInicio() == null || dto.getFechaFin() == null) {
            throw new IllegalArgumentException("Las fechas de inicio y fin del contrato son obligatorias.");
        }
        if (!dto.getFechaFin().isAfter(dto.getFechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin debe ser estrictamente posterior a la fecha de inicio.");
        }

        // 2. Validar Cliente
        Cliente cliente = clienteRepository.findById(dto.getClienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + dto.getClienteId()));

        // 3. Bloquear y validar Propiedad
        Propiedad propiedad = propiedadRepository.findByIdWithLock(dto.getPropiedadId())
                .orElseThrow(() -> new ResourceNotFoundException("Propiedad no encontrada con ID: " + dto.getPropiedadId()));

        if (!"Alquiler".equalsIgnoreCase(propiedad.getOperacion())) {
            throw new IllegalArgumentException("La propiedad ID=" + propiedad.getId() +
                    " está configurada para '" + propiedad.getOperacion() + "', no para Alquiler.");
        }

        if (Boolean.FALSE.equals(propiedad.getActivo()) || "Inactivo".equalsIgnoreCase(propiedad.getEstado())) {
            throw new IllegalStateException("La propiedad ID=" + propiedad.getId() + " no se encuentra activa en el catálogo.");
        }

        // 4. Validar permisos del Agente (Anti-IDOR)
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            if (propiedad.getAgente() == null || !propiedad.getAgente().getId().equals(usuarioActual.getId())) {
                throw new AccessDeniedException("Acceso denegado: solo puede registrar alquileres en propiedades asignadas a usted.");
            }
        }

        // 5. Validar estado inicial
        String estadoInicial = (dto.getEstado() != null && !dto.getEstado().isBlank())
                ? dto.getEstado().trim() : "Activo";

        if (!ESTADOS_PERMITIDOS.contains(estadoInicial)) {
            throw new IllegalArgumentException("Estado no permitido. Valores válidos: " + ESTADOS_PERMITIDOS);
        }

        // 6. Validar superposición de contratos activos
        if ("Activo".equalsIgnoreCase(estadoInicial)) {
            boolean solapado = alquilerRepository.existsOverlappingActiveLease(
                    propiedad.getId(), dto.getFechaInicio(), dto.getFechaFin(), null
            );
            if (solapado) {
                throw new IllegalStateException("Ya existe un contrato de alquiler activo para esta propiedad en las fechas especificadas.");
            }
        }

        // 7. Moneda y Monto
        String moneda = (dto.getMoneda() != null && !dto.getMoneda().isBlank())
                ? dto.getMoneda().trim().toUpperCase() : propiedad.getMoneda();

        // 8. Crear y persistir Alquiler
        Alquiler alquiler = new Alquiler(
                cliente,
                propiedad,
                dto.getFechaInicio(),
                dto.getFechaFin(),
                dto.getMontoMensual(),
                moneda,
                estadoInicial,
                dto.getCondiciones()
        );

        alquiler = alquilerRepository.save(alquiler);

        // 9. Sincronizar estado de la propiedad y generar comisión si nace 'Activo'
        if ("Activo".equalsIgnoreCase(estadoInicial)) {
            propiedad.setEstado("Alquilado");
            propiedadRepository.save(propiedad);
            comisionService.generarComisionAlquilerAutomatica(alquiler);
        }

        log.info("Contrato de alquiler registrado exitosamente con ID={} en estado '{}'", alquiler.getId(), estadoInicial);
        return new AlquilerResponseDTO(alquiler);
    }

    /**
     * Actualiza términos o condiciones de un contrato de alquiler.
     */
    @Transactional
    public AlquilerResponseDTO actualizarAlquiler(Integer id, AlquilerUpdateDTO dto, Usuario usuarioActual) {
        Alquiler alquiler = alquilerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alquiler no encontrado con ID: " + id));

        validarAcceso(alquiler, usuarioActual);

        if (dto.getClienteId() != null) {
            Cliente cliente = clienteRepository.findById(dto.getClienteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + dto.getClienteId()));
            alquiler.setCliente(cliente);
        }

        // Validar coherencia de fechas si se modifican
        if (dto.getFechaInicio() != null || dto.getFechaFin() != null) {
            java.time.LocalDate inicio = (dto.getFechaInicio() != null) ? dto.getFechaInicio() : alquiler.getFechaInicio();
            java.time.LocalDate fin = (dto.getFechaFin() != null) ? dto.getFechaFin() : alquiler.getFechaFin();

            if (!fin.isAfter(inicio)) {
                throw new IllegalArgumentException("La fecha de fin debe ser estrictamente posterior a la fecha de inicio.");
            }

            if ("Activo".equalsIgnoreCase(alquiler.getEstado())) {
                boolean solapado = alquilerRepository.existsOverlappingActiveLease(
                        alquiler.getPropiedad().getId(), inicio, fin, alquiler.getId()
                );
                if (solapado) {
                    throw new IllegalStateException("Las nuevas fechas se superponen con otro contrato activo de esta propiedad.");
                }
            }

            alquiler.setFechaInicio(inicio);
            alquiler.setFechaFin(fin);
        }

        if (dto.getMontoMensual() != null) {
            alquiler.setMontoMensual(dto.getMontoMensual());
        }

        if (dto.getMoneda() != null && !dto.getMoneda().isBlank()) {
            alquiler.setMoneda(dto.getMoneda().trim().toUpperCase());
        }

        if (dto.getCondiciones() != null) {
            alquiler.setCondiciones(dto.getCondiciones());
        }

        alquiler = alquilerRepository.save(alquiler);
        return new AlquilerResponseDTO(alquiler);
    }

    /**
     * Transiciona el estado del alquiler (Pendiente, Activo, Finalizado).
     * Sincroniza el estado de la propiedad correspondiente.
     */
    @Transactional
    public AlquilerResponseDTO cambiarEstado(Integer id, AlquilerEstadoDTO dto, Usuario usuarioActual) {
        Alquiler alquiler = alquilerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alquiler no encontrado con ID: " + id));

        validarAcceso(alquiler, usuarioActual);

        String nuevoEstado = dto.getEstado().trim();
        if (!ESTADOS_PERMITIDOS.contains(nuevoEstado)) {
            throw new IllegalArgumentException("Estado no permitido. Valores válidos: " + ESTADOS_PERMITIDOS);
        }

        String estadoAnterior = alquiler.getEstado();
        if (estadoAnterior.equalsIgnoreCase(nuevoEstado)) {
            return new AlquilerResponseDTO(alquiler);
        }

        // Bloquear propiedad para garantizar atomicidad
        final Integer propId = alquiler.getPropiedad().getId();
        Propiedad propiedad = propiedadRepository.findByIdWithLock(propId)
                .orElseThrow(() -> new ResourceNotFoundException("Propiedad no encontrada con ID: " + propId));

        if ("Activo".equalsIgnoreCase(nuevoEstado)) {
            boolean solapado = alquilerRepository.existsOverlappingActiveLease(
                    propiedad.getId(), alquiler.getFechaInicio(), alquiler.getFechaFin(), alquiler.getId()
            );
            if (solapado) {
                throw new IllegalStateException("No se puede activar el alquiler porque se superpone con otro contrato activo.");
            }
            propiedad.setEstado("Alquilado");
        } else if ("Finalizado".equalsIgnoreCase(nuevoEstado)) {
            // Si la propiedad estaba como 'Alquilado', revertir a 'Disponible' si no hay otros alquileres activos
            if ("Alquilado".equalsIgnoreCase(propiedad.getEstado())) {
                propiedad.setEstado("Disponible");
            }
        }

        alquiler.setEstado(nuevoEstado);
        if (dto.getCondiciones() != null && !dto.getCondiciones().isBlank()) {
            alquiler.setCondiciones(dto.getCondiciones());
        }

        alquiler = alquilerRepository.save(alquiler);
        propiedadRepository.save(propiedad);

        // Integración con módulo de Comisiones
        if ("Activo".equalsIgnoreCase(nuevoEstado) && !"Activo".equalsIgnoreCase(estadoAnterior)) {
            comisionService.generarComisionAlquilerAutomatica(alquiler);
        }

        log.info("Alquiler ID={} transicionó de '{}' a '{}' por usuario ID={}",
                alquiler.getId(), estadoAnterior, nuevoEstado, usuarioActual.getId());

        return new AlquilerResponseDTO(alquiler);
    }

    /**
     * Eliminación de un contrato de alquiler (exclusivo para ADMIN).
     * Protege integridad referencial con comisiones.
     */
    @Transactional
    public void eliminarAlquiler(Integer id, Usuario usuarioActual) {
        if (!"ADMIN".equalsIgnoreCase(usuarioActual.getRol())) {
            throw new AccessDeniedException("Solo un administrador puede eliminar contratos de alquiler.");
        }

        Alquiler alquiler = alquilerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alquiler no encontrado con ID: " + id));

        if (comisionRepository.existsByAlquilerId(id)) {
            throw new IllegalStateException("No se puede eliminar el contrato de alquiler ID=" + id +
                    " porque cuenta con una comisión asociada. Cancele o elimine la comisión previamente.");
        }

        // Si la propiedad estaba Alquilada por este contrato, restaurar a Disponible
        Propiedad propiedad = alquiler.getPropiedad();
        if (propiedad != null && "Activo".equalsIgnoreCase(alquiler.getEstado())
                && "Alquilado".equalsIgnoreCase(propiedad.getEstado())) {
            propiedad.setEstado("Disponible");
            propiedadRepository.save(propiedad);
        }

        alquilerRepository.delete(alquiler);
        log.info("Alquiler ID={} eliminado por administrador ID={}", id, usuarioActual.getId());
    }

    private void validarAcceso(Alquiler alquiler, Usuario usuarioActual) {
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            if (alquiler.getPropiedad() == null || alquiler.getPropiedad().getAgente() == null
                    || !alquiler.getPropiedad().getAgente().getId().equals(usuarioActual.getId())) {
                throw new AccessDeniedException("Acceso denegado: no cuenta con permisos para acceder a este contrato de alquiler.");
            }
        }
    }
}
