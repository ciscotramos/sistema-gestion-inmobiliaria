package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.ClienteCreateDTO;
import com.inmobiliaria.backend.dto.ClienteResponseDTO;
import com.inmobiliaria.backend.dto.ClienteUpdateDTO;
import com.inmobiliaria.backend.exception.DuplicateResourceException;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.Cliente;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.ClienteRepository;
import com.inmobiliaria.backend.repository.PropiedadRepository;
import com.inmobiliaria.backend.repository.UsuarioRepository;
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

/**
 * Servicio de negocio para la gestión integral de Clientes.
 *
 * Estrategia de consistencia Master/Replica (Read-Your-Own-Writes):
 * - Operaciones de escritura (crear, actualizar, desactivar) y lecturas individuales
 *   inmediatas (obtenerPorId) se ejecutan con @Transactional (readOnly = false) dirigidas al MASTER.
 * - Operaciones de consulta masiva (listarClientes) se ejecutan con @Transactional(readOnly = true)
 *   dirigidas a la REPLICA.
 *
 * Nota sobre concurrencia en email:
 * La tabla 'clientes' posee un índice B-Tree secundario en 'email' (no UNIQUE a nivel de DDL).
 * Para mitigar condiciones de carrera ante inserciones concurrentes dentro de la JVM,
 * la validación de unicidad de email se ejecuta bajo un monitor sincronizado a nivel de servicio.
 * Se documenta que en entornos distribuidos multi-nodo, una garantía absoluta requeriría
 * un constraint UNIQUE a nivel de base de datos o un distributed lock (Redis/DB pessimistic lock).
 */
@Service
@Transactional(readOnly = true)
public class ClienteService {

    private static final Logger log = LoggerFactory.getLogger(ClienteService.class);

    private final ClienteRepository clienteRepository;
    private final PropiedadRepository propiedadRepository;
    private final UsuarioRepository usuarioRepository;
    private final org.springframework.transaction.PlatformTransactionManager transactionManager;

    // Monitor de sincronización para validación concurrente de email dentro de la JVM
    private final Object emailConcurrencyLock = new Object();

    public ClienteService(
            ClienteRepository clienteRepository,
            PropiedadRepository propiedadRepository,
            UsuarioRepository usuarioRepository,
            org.springframework.transaction.PlatformTransactionManager transactionManager
    ) {
        this.clienteRepository = clienteRepository;
        this.propiedadRepository = propiedadRepository;
        this.usuarioRepository = usuarioRepository;
        this.transactionManager = transactionManager;
    }

    /**
     * Lista clientes con paginación y filtros dinámicos.
     * Dirigido a la RÉPLICA mediante readOnly = true.
     *
     * Reglas RBAC:
     * - ADMIN: consulta todos los clientes y puede filtrar por cualquier agente.
     * - AGENTE: solo consulta los clientes asignados a sí mismo y los clientes libres (sin asignar).
     */
    public Page<ClienteResponseDTO> listarClientes(
            String search,
            String tipo,
            String estado,
            Integer agenteId,
            Usuario usuarioActual,
            Pageable pageable
    ) {
        Specification<Cliente> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Filtro de Estado: Por defecto 'Activo' salvo que se indique explícitamente
            if (estado != null && !estado.isBlank()) {
                if (!"Todos".equalsIgnoreCase(estado.trim())) {
                    predicates.add(cb.equal(cb.lower(root.get("estado")), estado.trim().toLowerCase()));
                }
            } else {
                predicates.add(cb.equal(root.get("estado"), "Activo"));
            }

            // 2. Control de Acceso por Rol (Anti-IDOR)
            if ("AGENTE".equals(usuarioActual.getRol())) {
                Predicate esAsignadoAMi = cb.equal(root.get("agente").get("id"), usuarioActual.getId());
                Predicate esSinAsignar = cb.isNull(root.get("agente"));
                predicates.add(cb.or(esAsignadoAMi, esSinAsignar));
            } else if ("ADMIN".equals(usuarioActual.getRol()) && agenteId != null) {
                predicates.add(cb.equal(root.get("agente").get("id"), agenteId));
            }

            // 3. Filtro por Tipo de Cliente
            if (tipo != null && !tipo.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("tipo")), tipo.trim().toLowerCase()));
            }

            // 4. Búsqueda Textual (nombre, apellido, email, teléfono)
            if (search != null && !search.isBlank()) {
                String term = "%" + search.trim().toLowerCase() + "%";
                Predicate nom = cb.like(cb.lower(root.get("nombre")), term);
                Predicate ape = cb.like(cb.lower(root.get("apellido")), term);
                Predicate mail = cb.like(cb.lower(root.get("email")), term);
                Predicate tel = cb.like(cb.lower(root.get("telefono")), term);
                predicates.add(cb.or(nom, ape, mail, tel));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return clienteRepository.findAll(spec, pageable).map(ClienteResponseDTO::new);
    }

    /**
     * Consulta un cliente por su ID con garantía Read-Your-Own-Writes.
     * Dirigido al MASTER mediante @Transactional (readOnly = false) para asegurar
     * consistencia inmediata posterior a una escritura.
     */
    @Transactional(readOnly = false)
    public ClienteResponseDTO obtenerPorId(Integer id, Usuario usuarioActual) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + id));

        validarAccesoCliente(cliente, usuarioActual);

        return new ClienteResponseDTO(cliente);
    }

    /**
     * Registra un nuevo cliente en el sistema.
     * Dirigido al MASTER.
     */
    @Transactional
    public ClienteResponseDTO crearCliente(ClienteCreateDTO dto, Usuario usuarioActual) {
        String normalizedEmail = normalizeEmail(dto.getEmail());
        String normalizedTelefono = normalizeString(dto.getTelefono());

        if (normalizedEmail == null && normalizedTelefono == null) {
            throw new IllegalArgumentException("Debe proporcionar al menos un medio de contacto: correo electrónico o teléfono.");
        }

        // Validación de unicidad de email con monitor de sincronización para concurrencia local
        if (normalizedEmail != null) {
            synchronized (emailConcurrencyLock) {
                if (clienteRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                    throw new DuplicateResourceException("El correo '" + normalizedEmail + "' ya se encuentra registrado para otro cliente.");
                }
            }
        }

        Propiedad propiedadInteres = null;
        if (dto.getPropiedadInteresId() != null) {
            propiedadInteres = propiedadRepository.findById(dto.getPropiedadInteresId())
                    .orElseThrow(() -> new ResourceNotFoundException("Propiedad de interés no encontrada con ID: " + dto.getPropiedadInteresId()));
        }

        Usuario agente = null;
        if ("ADMIN".equals(usuarioActual.getRol())) {
            if (dto.getAgenteId() != null) {
                agente = usuarioRepository.findById(dto.getAgenteId())
                        .orElseThrow(() -> new ResourceNotFoundException("Agente no encontrado con ID: " + dto.getAgenteId()));
            }
        } else {
            // Un AGENTE siempre crea clientes asignados a sí mismo
            agente = usuarioActual;
        }

        Cliente nuevoCliente = new Cliente(
                dto.getNombre().trim(),
                normalizeString(dto.getApellido()),
                normalizedEmail,
                normalizedTelefono,
                normalizeString(dto.getTipo()),
                (dto.getOrigen() != null && !dto.getOrigen().isBlank()) ? dto.getOrigen().trim() : "Registro manual",
                propiedadInteres,
                agente,
                (dto.getEstado() != null && !dto.getEstado().isBlank()) ? dto.getEstado().trim() : "Activo"
        );

        Cliente guardado;
        synchronized (emailConcurrencyLock) {
            org.springframework.transaction.support.TransactionTemplate txTemplate =
                    new org.springframework.transaction.support.TransactionTemplate(transactionManager);
            txTemplate.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            guardado = txTemplate.execute(status -> {
                if (normalizedEmail != null && clienteRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                    throw new DuplicateResourceException("El correo '" + normalizedEmail + "' ya se encuentra registrado para otro cliente.");
                }
                return clienteRepository.save(nuevoCliente);
            });
        }

        log.info("Cliente creado exitosamente con ID: {} por usuario: {}", guardado.getId(), usuarioActual.getEmail());
        return new ClienteResponseDTO(guardado);
    }

    /**
     * Actualiza la información de un cliente existente.
     * Dirigido al MASTER.
     */
    @Transactional
    public ClienteResponseDTO actualizarCliente(Integer id, ClienteUpdateDTO dto, Usuario usuarioActual) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + id));

        validarAccesoCliente(cliente, usuarioActual);

        String normalizedEmail = normalizeEmail(dto.getEmail());
        String normalizedTelefono = normalizeString(dto.getTelefono());

        if (normalizedEmail == null && normalizedTelefono == null) {
            throw new IllegalArgumentException("Debe proporcionar al menos un medio de contacto: correo electrónico o teléfono.");
        }

        // Validación de unicidad de email si ha cambiado
        if (normalizedEmail != null) {
            synchronized (emailConcurrencyLock) {
                if (clienteRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
                    throw new DuplicateResourceException("El correo '" + normalizedEmail + "' ya pertenece a otro cliente registrado.");
                }
            }
        }

        cliente.setNombre(dto.getNombre().trim());
        cliente.setApellido(normalizeString(dto.getApellido()));
        cliente.setEmail(normalizedEmail);
        cliente.setTelefono(normalizedTelefono);

        if (dto.getTipo() != null) {
            cliente.setTipo(normalizeString(dto.getTipo()));
        }

        if (dto.getOrigen() != null && !dto.getOrigen().isBlank()) {
            cliente.setOrigen(dto.getOrigen().trim());
        }

        if (dto.getEstado() != null && !dto.getEstado().isBlank()) {
            cliente.setEstado(dto.getEstado().trim());
        }

        if (dto.getPropiedadInteresId() != null) {
            Propiedad propiedad = propiedadRepository.findById(dto.getPropiedadInteresId())
                    .orElseThrow(() -> new ResourceNotFoundException("Propiedad no encontrada con ID: " + dto.getPropiedadInteresId()));
            cliente.setPropiedadInteres(propiedad);
        } else {
            cliente.setPropiedadInteres(null);
        }

        // Manejo de asignación de agente según rol
        if ("ADMIN".equals(usuarioActual.getRol())) {
            if (dto.getAgenteId() != null) {
                Usuario nuevoAgente = usuarioRepository.findById(dto.getAgenteId())
                        .orElseThrow(() -> new ResourceNotFoundException("Agente no encontrado con ID: " + dto.getAgenteId()));
                cliente.setAgente(nuevoAgente);
            } else {
                cliente.setAgente(null);
            }
        } else if ("AGENTE".equals(usuarioActual.getRol())) {
            // Si el cliente estaba sin asignar, el agente se lo autoasigna
            if (cliente.getAgente() == null) {
                cliente.setAgente(usuarioActual);
            }
        }

        Cliente actualizado = clienteRepository.save(cliente);
        log.info("Cliente actualizado con ID: {} por usuario: {}", actualizado.getId(), usuarioActual.getEmail());
        return new ClienteResponseDTO(actualizado);
    }

    /**
     * Eliminación lógica (desactivación) de un cliente.
     * Dirigido al MASTER.
     * Preserva intacto el historial y previene errores de FK en operaciones y alquileres.
     */
    @Transactional
    public void desactivarCliente(Integer id, Usuario usuarioActual) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + id));

        validarAccesoCliente(cliente, usuarioActual);

        cliente.setEstado("Inactivo");
        clienteRepository.save(cliente);
        log.info("Cliente desactivado lógicamente con ID: {} por usuario: {}", id, usuarioActual.getEmail());
    }

    /**
     * Valida si el usuario en sesión tiene permisos para consultar o modificar el cliente.
     * Un AGENTE solo puede gestionar sus clientes propios o clientes no asignados.
     */
    public void validarAccesoCliente(Cliente cliente, Usuario usuarioActual) {
        if ("AGENTE".equals(usuarioActual.getRol())) {
            if (cliente.getAgente() != null && !cliente.getAgente().getId().equals(usuarioActual.getId())) {
                throw new AccessDeniedException("Acceso denegado: No cuenta con permisos para gestionar un cliente asignado a otro agente.");
            }
        }
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase();
    }

    private String normalizeString(String val) {
        if (val == null || val.isBlank()) {
            return null;
        }
        return val.trim();
    }
}
