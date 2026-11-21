package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.SolicitudVisitaEstadoDTO;
import com.inmobiliaria.backend.dto.SolicitudVisitaPublicDTO;
import com.inmobiliaria.backend.dto.SolicitudVisitaResponseDTO;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.Cliente;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.SolicitudVisita;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.ClienteRepository;
import com.inmobiliaria.backend.repository.PropiedadRepository;
import com.inmobiliaria.backend.repository.SolicitudVisitaRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class SolicitudVisitaService {

    private static final Logger log = LoggerFactory.getLogger(SolicitudVisitaService.class);

    private final SolicitudVisitaRepository solicitudVisitaRepository;
    private final ClienteRepository clienteRepository;
    private final PropiedadRepository propiedadRepository;

    private final Object emailConcurrencyLock = new Object();

    public SolicitudVisitaService(
            SolicitudVisitaRepository solicitudVisitaRepository,
            ClienteRepository clienteRepository,
            PropiedadRepository propiedadRepository
    ) {
        this.solicitudVisitaRepository = solicitudVisitaRepository;
        this.clienteRepository = clienteRepository;
        this.propiedadRepository = propiedadRepository;
    }

    /**
     * Registro público de una solicitud de visita desde el portal web.
     * Resuelve o crea el Cliente, valida la Propiedad y hereda el Asesor inmobiliario.
     */
    @Transactional
    public SolicitudVisitaResponseDTO crearSolicitudVisitaPublica(SolicitudVisitaPublicDTO dto) {
        log.info("Procesando registro público de solicitud de visita: propiedadId={}, fechaPreferida={}",
                dto.getPropiedadId(), dto.getFechaPreferida());

        String normalizedEmail = (dto.getEmail() != null && !dto.getEmail().isBlank())
                ? dto.getEmail().trim().toLowerCase() : null;
        String normalizedTelefono = (dto.getTelefono() != null && !dto.getTelefono().isBlank())
                ? dto.getTelefono().trim() : null;

        if (normalizedEmail == null && normalizedTelefono == null) {
            throw new IllegalArgumentException("Debe proporcionar al menos un medio de contacto: correo electrónico o teléfono.");
        }

        // 1. Validar Propiedad
        Propiedad propiedad = propiedadRepository.findById(dto.getPropiedadId())
                .orElseThrow(() -> new ResourceNotFoundException("Propiedad no encontrada con ID: " + dto.getPropiedadId()));

        // 2. Resolver o crear el Cliente
        Cliente cliente = resolverOCrearCliente(
                dto.getNombre(),
                dto.getApellido(),
                normalizedEmail,
                normalizedTelefono,
                propiedad
        );

        // 3. Heredar Agente de la Propiedad (puede ser null si la propiedad no tiene asesor asignado)
        Usuario agente = propiedad.getAgente();

        // 4. Crear Solicitud de Visita
        SolicitudVisita visita = new SolicitudVisita();
        visita.setCliente(cliente);
        visita.setPropiedad(propiedad);
        visita.setAgente(agente);
        visita.setFechaPreferida(dto.getFechaPreferida());
        visita.setFranjaHoraria(dto.getFranjaHoraria() != null ? dto.getFranjaHoraria().trim() : null);
        visita.setMensajeAdicional(dto.getMensajeAdicional() != null ? dto.getMensajeAdicional().trim() : null);
        visita.setEstado("Pendiente");

        visita = solicitudVisitaRepository.save(visita);
        log.info("Solicitud de visita registrada con ID={} para propiedad ID={} y agente ID={}",
                visita.getId(), propiedad.getId(), agente != null ? agente.getId() : null);

        return new SolicitudVisitaResponseDTO(visita);
    }

    /**
     * Lista solicitudes de visita con paginación y filtros dinámicos (RÉPLICA).
     */
    public Page<SolicitudVisitaResponseDTO> listarSolicitudes(
            String search,
            String estado,
            Integer propiedadId,
            Integer agenteId,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            Usuario usuarioActual,
            Pageable pageable
    ) {
        Specification<SolicitudVisita> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. RBAC (Anti-IDOR)
            if ("AGENTE".equals(usuarioActual.getRol())) {
                Predicate asignadoAMi = cb.equal(root.get("agente").get("id"), usuarioActual.getId());
                Predicate sinAsignar = cb.isNull(root.get("agente"));
                predicates.add(cb.or(asignadoAMi, sinAsignar));
            } else if ("ADMIN".equals(usuarioActual.getRol()) && agenteId != null) {
                predicates.add(cb.equal(root.get("agente").get("id"), agenteId));
            }

            // 2. Filtro por Estado
            if (estado != null && !estado.isBlank() && !"Todos".equalsIgnoreCase(estado.trim())) {
                predicates.add(cb.equal(cb.lower(root.get("estado")), estado.trim().toLowerCase()));
            }

            // 3. Filtro por Propiedad
            if (propiedadId != null) {
                predicates.add(cb.equal(root.get("propiedad").get("id"), propiedadId));
            }

            // 4. Filtro por Rango de Fechas
            if (fechaDesde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaPreferida"), fechaDesde));
            }
            if (fechaHasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaPreferida"), fechaHasta));
            }

            // 5. Búsqueda Textual
            if (search != null && !search.isBlank()) {
                String term = "%" + search.trim().toLowerCase() + "%";
                Join<SolicitudVisita, Cliente> clienteJoin = root.join("cliente", JoinType.LEFT);
                Join<SolicitudVisita, Propiedad> propiedadJoin = root.join("propiedad", JoinType.LEFT);

                Predicate nom = cb.like(cb.lower(clienteJoin.get("nombre")), term);
                Predicate ape = cb.like(cb.lower(clienteJoin.get("apellido")), term);
                Predicate mail = cb.like(cb.lower(clienteJoin.get("email")), term);
                Predicate tel = cb.like(cb.lower(clienteJoin.get("telefono")), term);
                Predicate propTit = cb.like(cb.lower(propiedadJoin.get("titulo")), term);
                Predicate propDir = cb.like(cb.lower(propiedadJoin.get("direccion")), term);
                Predicate msg = cb.like(cb.lower(root.get("mensajeAdicional")), term);

                predicates.add(cb.or(nom, ape, mail, tel, propTit, propDir, msg));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return solicitudVisitaRepository.findAll(spec, pageable).map(SolicitudVisitaResponseDTO::new);
    }

    /**
     * Consulta detalle de una solicitud de visita por ID (MASTER - Read-Your-Own-Writes).
     */
    @Transactional(readOnly = false)
    public SolicitudVisitaResponseDTO obtenerPorId(Integer id, Usuario usuarioActual) {
        SolicitudVisita visita = solicitudVisitaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitud de visita no encontrada con ID: " + id));

        validarAccesoVisita(visita, usuarioActual);

        return new SolicitudVisitaResponseDTO(visita);
    }

    /**
     * Actualiza el estado de una solicitud de visita.
     */
    @Transactional
    public SolicitudVisitaResponseDTO actualizarEstado(Integer id, SolicitudVisitaEstadoDTO dto, Usuario usuarioActual) {
        SolicitudVisita visita = solicitudVisitaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitud de visita no encontrada con ID: " + id));

        validarAccesoVisita(visita, usuarioActual);

        // Si estaba sin asignar y un agente actualiza su estado, se autoasigna
        if (visita.getAgente() == null && "AGENTE".equals(usuarioActual.getRol())) {
            visita.setAgente(usuarioActual);
        }

        visita.setEstado(dto.getEstado());
        visita = solicitudVisitaRepository.save(visita);
        log.info("Estado de solicitud de visita ID={} actualizado a '{}' por usuario ID={}",
                id, dto.getEstado(), usuarioActual.getId());

        return new SolicitudVisitaResponseDTO(visita);
    }

    /**
     * Resuelve un cliente existente por email o teléfono; de no existir, crea un nuevo cliente.
     */
    private Cliente resolverOCrearCliente(
            String nombre,
            String apellido,
            String normalizedEmail,
            String normalizedTelefono,
            Propiedad propiedad
    ) {
        Cliente cliente = null;

        if (normalizedEmail != null) {
            cliente = clienteRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        }
        if (cliente == null && normalizedTelefono != null) {
            cliente = clienteRepository.findByTelefono(normalizedTelefono).orElse(null);
        }

        if (cliente != null) {
            log.info("Cliente existente encontrado con ID={} para solicitud de visita", cliente.getId());
            return cliente;
        }

        Cliente nuevoCliente = new Cliente();
        nuevoCliente.setNombre(nombre != null ? nombre.trim() : "Anónimo");
        nuevoCliente.setApellido(apellido != null && !apellido.isBlank() ? apellido.trim() : null);
        nuevoCliente.setEmail(normalizedEmail);
        nuevoCliente.setTelefono(normalizedTelefono);
        nuevoCliente.setTipo("Interesado");
        nuevoCliente.setOrigen("Solicitud de visita");
        nuevoCliente.setPropiedadInteres(propiedad);
        nuevoCliente.setEstado("Activo");

        if (normalizedEmail != null) {
            synchronized (emailConcurrencyLock) {
                Optional<Cliente> existing = clienteRepository.findByEmailIgnoreCase(normalizedEmail);
                if (existing.isPresent()) {
                    return existing.get();
                }
                return clienteRepository.save(nuevoCliente);
            }
        } else {
            return clienteRepository.save(nuevoCliente);
        }
    }

    /**
     * Regla Anti-IDOR para restringir accesos según rol y asignación de asesor.
     */
    private void validarAccesoVisita(SolicitudVisita visita, Usuario usuarioActual) {
        if ("ADMIN".equals(usuarioActual.getRol())) {
            return;
        }

        if ("AGENTE".equals(usuarioActual.getRol())) {
            if (visita.getAgente() == null) {
                return; // Solicitud libre/sin asignar accesible para ser reclamada
            }
            if (visita.getAgente().getId().equals(usuarioActual.getId())) {
                return; // Solicitud asignada al agente actual
            }
            throw new AccessDeniedException("No tiene permisos para acceder a una solicitud de visita asignada a otro asesor.");
        }

        throw new AccessDeniedException("Rol no autorizado para acceder a esta solicitud de visita.");
    }
}
