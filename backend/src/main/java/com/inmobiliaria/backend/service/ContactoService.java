package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.*;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.*;
import com.inmobiliaria.backend.repository.*;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ContactoService {

    private static final Logger log = LoggerFactory.getLogger(ContactoService.class);

    private final ContactoRepository contactoRepository;
    private final ClienteRepository clienteRepository;
    private final PropiedadRepository propiedadRepository;
    private final UsuarioRepository usuarioRepository;
    private final SeguimientoContactoRepository seguimientoContactoRepository;

    private final Object emailConcurrencyLock = new Object();

    public ContactoService(
            ContactoRepository contactoRepository,
            ClienteRepository clienteRepository,
            PropiedadRepository propiedadRepository,
            UsuarioRepository usuarioRepository,
            SeguimientoContactoRepository seguimientoContactoRepository
    ) {
        this.contactoRepository = contactoRepository;
        this.clienteRepository = clienteRepository;
        this.propiedadRepository = propiedadRepository;
        this.usuarioRepository = usuarioRepository;
        this.seguimientoContactoRepository = seguimientoContactoRepository;
    }

    /**
     * Registro público de un contacto desde el portal web.
     * Resuelve o crea automáticamente el Cliente y asocia la Propiedad y Agente (si corresponde).
     */
    @Transactional
    public ContactoResponseDTO crearContactoPublico(ContactoPublicCreateDTO dto) {
        log.info("Procesando registro público de contacto: email={}, telefono={}, propiedadId={}",
                dto.getEmail(), dto.getTelefono(), dto.getPropiedadId());

        String normalizedEmail = (dto.getEmail() != null && !dto.getEmail().isBlank())
                ? dto.getEmail().trim().toLowerCase() : null;
        String normalizedTelefono = (dto.getTelefono() != null && !dto.getTelefono().isBlank())
                ? dto.getTelefono().trim() : null;

        if (normalizedEmail == null && normalizedTelefono == null) {
            throw new IllegalArgumentException("Debe proporcionar al menos un medio de contacto: correo electrónico o teléfono.");
        }

        // 1. Resolver o crear el Cliente
        Cliente cliente = resolverOCrearCliente(
                dto.getNombre(),
                dto.getApellido(),
                normalizedEmail,
                normalizedTelefono,
                dto.getPropiedadId()
        );

        // 2. Resolver Propiedad y Agente asignado
        Propiedad propiedad = null;
        Usuario agente = null;
        String tipo = "Contacto general";

        if (dto.getPropiedadId() != null) {
            propiedad = propiedadRepository.findById(dto.getPropiedadId())
                    .orElseThrow(() -> new ResourceNotFoundException("Propiedad no encontrada con ID: " + dto.getPropiedadId()));
            agente = propiedad.getAgente();
            tipo = "Contacto desde propiedad";
        }

        // 3. Crear Contacto
        Contacto contacto = new Contacto();
        contacto.setCliente(cliente);
        contacto.setPropiedad(propiedad);
        contacto.setAgente(agente);
        contacto.setTipo(tipo);
        contacto.setMensaje(dto.getMensaje().trim());
        contacto.setEstado("Pendiente");

        contacto = contactoRepository.save(contacto);
        log.info("Contacto registrado con ID={} para cliente ID={} y agente ID={}",
                contacto.getId(), cliente.getId(), agente != null ? agente.getId() : null);

        return new ContactoResponseDTO(contacto);
    }

    /**
     * Lista contactos con paginación y filtros dinámicos (RÉPLICA).
     */
    public Page<ContactoResponseDTO> listarContactos(
            String search,
            String tipo,
            String estado,
            Integer agenteId,
            Usuario usuarioActual,
            Pageable pageable
    ) {
        Specification<Contacto> spec = (root, query, cb) -> {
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

            // 3. Filtro por Tipo de Contacto
            if (tipo != null && !tipo.isBlank() && !"Todos".equalsIgnoreCase(tipo.trim())) {
                predicates.add(cb.equal(cb.lower(root.get("tipo")), tipo.trim().toLowerCase()));
            }

            // 4. Búsqueda Textual
            if (search != null && !search.isBlank()) {
                String term = "%" + search.trim().toLowerCase() + "%";
                Join<Contacto, Cliente> clienteJoin = root.join("cliente", JoinType.LEFT);
                Join<Contacto, Propiedad> propiedadJoin = root.join("propiedad", JoinType.LEFT);

                Predicate nom = cb.like(cb.lower(clienteJoin.get("nombre")), term);
                Predicate ape = cb.like(cb.lower(clienteJoin.get("apellido")), term);
                Predicate mail = cb.like(cb.lower(clienteJoin.get("email")), term);
                Predicate tel = cb.like(cb.lower(clienteJoin.get("telefono")), term);
                Predicate msg = cb.like(cb.lower(root.get("mensaje")), term);
                Predicate propTit = cb.like(cb.lower(propiedadJoin.get("titulo")), term);

                predicates.add(cb.or(nom, ape, mail, tel, msg, propTit));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return contactoRepository.findAll(spec, pageable).map(contacto -> {
            ContactoResponseDTO dto = new ContactoResponseDTO(contacto);
            dto.setSeguimientosCount((int) seguimientoContactoRepository.countByContactoId(contacto.getId()));
            return dto;
        });
    }

    /**
     * Consulta detalle de un contacto por ID con garantía Read-Your-Own-Writes (MASTER).
     */
    @Transactional(readOnly = false)
    public ContactoResponseDTO obtenerPorId(Integer id, Usuario usuarioActual) {
        Contacto contacto = contactoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contacto no encontrado con ID: " + id));

        validarAccesoContacto(contacto, usuarioActual);

        ContactoResponseDTO dto = new ContactoResponseDTO(contacto);
        List<SeguimientoResponseDTO> seguimientos = seguimientoContactoRepository
                .findByContactoIdOrderByCreadoEnDesc(id)
                .stream()
                .map(SeguimientoResponseDTO::new)
                .toList();

        dto.setSeguimientos(seguimientos);
        dto.setSeguimientosCount(seguimientos.size());
        return dto;
    }

    /**
     * Actualiza el estado de un contacto.
     */
    @Transactional
    public ContactoResponseDTO actualizarEstado(Integer id, ContactoEstadoDTO dto, Usuario usuarioActual) {
        Contacto contacto = contactoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contacto no encontrado con ID: " + id));

        validarAccesoContacto(contacto, usuarioActual);

        // Si el contacto estaba sin asignar y un agente lo toma, se autoasigna
        if (contacto.getAgente() == null && "AGENTE".equals(usuarioActual.getRol())) {
            contacto.setAgente(usuarioActual);
        }

        contacto.setEstado(dto.getEstado());
        contacto = contactoRepository.save(contacto);
        log.info("Estado de contacto ID={} actualizado a '{}' por usuario ID={}",
                id, dto.getEstado(), usuarioActual.getId());

        return obtenerPorId(id, usuarioActual);
    }

    /**
     * Asigna o reasigna un contacto a un agente (Exclusivo para ADMIN).
     */
    @Transactional
    public ContactoResponseDTO asignarAgente(Integer id, ContactoAsignarDTO dto, Usuario usuarioActual) {
        if (!"ADMIN".equals(usuarioActual.getRol())) {
            throw new AccessDeniedException("Solo los administradores pueden reasignar contactos a otros asesores.");
        }

        Contacto contacto = contactoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contacto no encontrado con ID: " + id));

        Usuario agente = usuarioRepository.findById(dto.getAgenteId())
                .orElseThrow(() -> new ResourceNotFoundException("Agente no encontrado con ID: " + dto.getAgenteId()));

        if (!"Activo".equalsIgnoreCase(agente.getEstado())) {
            throw new IllegalArgumentException("El asesor inmobiliario seleccionado no se encuentra activo.");
        }

        contacto.setAgente(agente);
        contacto = contactoRepository.save(contacto);
        log.info("Contacto ID={} asignado al agente ID={} por admin ID={}",
                id, agente.getId(), usuarioActual.getId());

        return obtenerPorId(id, usuarioActual);
    }

    /**
     * Agrega una nota de seguimiento a un contacto.
     */
    @Transactional
    public SeguimientoResponseDTO agregarSeguimiento(Integer id, SeguimientoCreateDTO dto, Usuario usuarioActual) {
        Contacto contacto = contactoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contacto no encontrado con ID: " + id));

        validarAccesoContacto(contacto, usuarioActual);

        // Autoasignar al agente si estaba libre
        if (contacto.getAgente() == null && "AGENTE".equals(usuarioActual.getRol())) {
            contacto.setAgente(usuarioActual);
        }

        // Si el estado era 'Pendiente', transiciona a 'En atención'
        if ("Pendiente".equalsIgnoreCase(contacto.getEstado())) {
            contacto.setEstado("En atención");
        }
        contactoRepository.save(contacto);

        SeguimientoContacto seguimiento = new SeguimientoContacto(contacto, usuarioActual, dto.getNota().trim());
        seguimiento = seguimientoContactoRepository.save(seguimiento);
        log.info("Seguimiento ID={} agregado a contacto ID={} por usuario ID={}",
                seguimiento.getId(), id, usuarioActual.getId());

        return new SeguimientoResponseDTO(seguimiento);
    }

    /**
     * Lista los seguimientos de un contacto en orden cronológico descendente.
     */
    public List<SeguimientoResponseDTO> listarSeguimientos(Integer id, Usuario usuarioActual) {
        Contacto contacto = contactoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contacto no encontrado con ID: " + id));

        validarAccesoContacto(contacto, usuarioActual);

        return seguimientoContactoRepository.findByContactoIdOrderByCreadoEnDesc(id)
                .stream()
                .map(SeguimientoResponseDTO::new)
                .toList();
    }

    /**
     * Resuelve un cliente existente por email o teléfono; de no existir, crea un nuevo cliente.
     */
    private Cliente resolverOCrearCliente(
            String nombre,
            String apellido,
            String normalizedEmail,
            String normalizedTelefono,
            Integer propiedadId
    ) {
        Cliente cliente = null;

        if (normalizedEmail != null) {
            cliente = clienteRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        }
        if (cliente == null && normalizedTelefono != null) {
            cliente = clienteRepository.findByTelefono(normalizedTelefono).orElse(null);
        }

        if (cliente != null) {
            log.info("Cliente existente encontrado con ID={}", cliente.getId());
            return cliente;
        }

        // Crear nuevo cliente
        Cliente nuevoCliente = new Cliente();
        nuevoCliente.setNombre(nombre != null ? nombre.trim() : "Anónimo");
        nuevoCliente.setApellido(apellido != null && !apellido.isBlank() ? apellido.trim() : null);
        nuevoCliente.setEmail(normalizedEmail);
        nuevoCliente.setTelefono(normalizedTelefono);
        nuevoCliente.setTipo("Interesado");
        nuevoCliente.setOrigen(propiedadId != null ? "Contacto desde propiedad" : "Contacto general");
        nuevoCliente.setEstado("Activo");

        if (propiedadId != null) {
            propiedadRepository.findById(propiedadId).ifPresent(nuevoCliente::setPropiedadInteres);
        }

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
    private void validarAccesoContacto(Contacto contacto, Usuario usuarioActual) {
        if ("ADMIN".equals(usuarioActual.getRol())) {
            return;
        }

        if ("AGENTE".equals(usuarioActual.getRol())) {
            if (contacto.getAgente() == null) {
                return; // Contacto libre/sin asignar accesible para ser reclamado
            }
            if (contacto.getAgente().getId().equals(usuarioActual.getId())) {
                return; // Contacto asignado al agente actual
            }
            throw new AccessDeniedException("No tiene permisos para acceder a un contacto asignado a otro asesor.");
        }

        throw new AccessDeniedException("Rol no autorizado para acceder a este contacto.");
    }
}
