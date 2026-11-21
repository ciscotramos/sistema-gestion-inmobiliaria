package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.*;
import com.inmobiliaria.backend.exception.ResourceNotFoundException;
import com.inmobiliaria.backend.model.Alquiler;
import com.inmobiliaria.backend.model.Comision;
import com.inmobiliaria.backend.model.Operacion;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.AlquilerRepository;
import com.inmobiliaria.backend.repository.ComisionRepository;
import com.inmobiliaria.backend.repository.OperacionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ComisionService {

    private static final Logger log = LoggerFactory.getLogger(ComisionService.class);

    public static final BigDecimal PORCENTAJE_VENTA = new BigDecimal("3.00");
    public static final BigDecimal PORCENTAJE_ALQUILER = new BigDecimal("100.00");

    private final ComisionRepository comisionRepository;
    private final OperacionRepository operacionRepository;
    private final AlquilerRepository alquilerRepository;

    public ComisionService(
            ComisionRepository comisionRepository,
            OperacionRepository operacionRepository,
            AlquilerRepository alquilerRepository
    ) {
        this.comisionRepository = comisionRepository;
        this.operacionRepository = operacionRepository;
        this.alquilerRepository = alquilerRepository;
    }

    /**
     * Lista comisiones paginadas aplicando filtros y aislamiento Anti-IDOR para agentes.
     */
    @Transactional(readOnly = true)
    public Page<ComisionResponseDTO> listarComisiones(Specification<Comision> spec, Pageable pageable, Usuario usuarioActual) {
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            Specification<Comision> agenteSpec = (root, query, cb) ->
                    cb.equal(root.get("agente").get("id"), usuarioActual.getId());
            spec = (spec == null) ? agenteSpec : spec.and(agenteSpec);
        }
        return comisionRepository.findAll(spec, pageable).map(ComisionResponseDTO::new);
    }

    /**
     * Obtiene el detalle de una comisión por ID validando permisos de acceso.
     */
    @Transactional(readOnly = true)
    public ComisionResponseDTO obtenerPorId(Integer id, Usuario usuarioActual) {
        Comision comision = comisionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comisión no encontrada con ID: " + id));

        validarAcceso(comision, usuarioActual);

        return new ComisionResponseDTO(comision);
    }

    /**
     * Retorna el resumen consolidado de comisiones segregado por moneda (USD y PEN).
     * ADMIN obtiene el resumen global. AGENTE obtiene exclusivamente su resumen personal.
     */
    @Transactional(readOnly = true)
    public ComisionResumenDTO obtenerResumen(Usuario usuarioActual) {
        List<Comision> lista;
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            lista = comisionRepository.findByAgenteId(usuarioActual.getId());
        } else {
            lista = comisionRepository.findAll();
        }

        ComisionResumenDTO resumen = new ComisionResumenDTO();
        for (Comision c : lista) {
            String moneda = c.getMoneda() != null ? c.getMoneda().trim().toUpperCase() : "USD";
            if ("USD".equals(moneda)) {
                resumen.getUsd().acumular(c.getEstado(), c.getMontoComision());
            } else if ("PEN".equals(moneda)) {
                resumen.getPen().acumular(c.getEstado(), c.getMontoComision());
            }
        }
        return resumen;
    }

    /**
     * Registro manual de comisión por ADMIN.
     * Aplica bloqueo pesimista en la entidad origen para serializar la generación.
     */
    @Transactional
    public ComisionResponseDTO crearComisionManual(ComisionCreateDTO dto, Usuario usuarioActual) {
        if (!"ADMIN".equalsIgnoreCase(usuarioActual.getRol())) {
            throw new AccessDeniedException("Solo un administrador puede registrar comisiones manualmente.");
        }

        String tipo = dto.getTipoOperacion() != null ? dto.getTipoOperacion().trim() : "";

        if ("Venta".equalsIgnoreCase(tipo)) {
            if (dto.getOperacionId() == null || dto.getAlquilerId() != null) {
                throw new IllegalArgumentException("Para tipo 'Venta', debe proporcionar 'operacionId' y omitir 'alquilerId'.");
            }

            Operacion operacion = operacionRepository.findByIdWithLock(dto.getOperacionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Operación no encontrada con ID: " + dto.getOperacionId()));

            if (!"Concretada".equalsIgnoreCase(operacion.getEstado())) {
                throw new IllegalStateException("Solo se pueden generar comisiones para operaciones en estado 'Concretada'. Estado actual: " + operacion.getEstado());
            }

            if (comisionRepository.existsByOperacionId(operacion.getId())) {
                throw new IllegalStateException("Ya existe una comisión registrada para la operación ID=" + operacion.getId());
            }

            Comision comision = construirComisionVenta(operacion);
            comision = comisionRepository.save(comision);

            log.info("Comisión de venta ID={} creada manualmente para operación ID={} por admin ID={}",
                    comision.getId(), operacion.getId(), usuarioActual.getId());
            return new ComisionResponseDTO(comision);

        } else if ("Alquiler".equalsIgnoreCase(tipo)) {
            if (dto.getAlquilerId() == null || dto.getOperacionId() != null) {
                throw new IllegalArgumentException("Para tipo 'Alquiler', debe proporcionar 'alquilerId' y omitir 'operacionId'.");
            }

            Alquiler alquiler = alquilerRepository.findByIdWithLock(dto.getAlquilerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Alquiler no encontrado con ID: " + dto.getAlquilerId()));

            if (!"Activo".equalsIgnoreCase(alquiler.getEstado())) {
                throw new IllegalStateException("Solo se pueden generar comisiones para contratos de alquiler en estado 'Activo'. Estado actual: " + alquiler.getEstado());
            }

            if (comisionRepository.existsByAlquilerId(alquiler.getId())) {
                throw new IllegalStateException("Ya existe una comisión registrada para el contrato de alquiler ID=" + alquiler.getId());
            }

            Comision comision = construirComisionAlquiler(alquiler);
            comision = comisionRepository.save(comision);

            log.info("Comisión de alquiler ID={} creada manualmente para contrato ID={} por admin ID={}",
                    comision.getId(), alquiler.getId(), usuarioActual.getId());
            return new ComisionResponseDTO(comision);

        } else {
            throw new IllegalArgumentException("Tipo de operación no soportado: " + tipo + ". Debe ser 'Venta' o 'Alquiler'.");
        }
    }

    /**
     * Generación automática de comisión por venta al transicionar a 'Concretada'.
     * Serializa la transacción bloqueando la fila de la operación para evitar duplicados concurrentes.
     */
    @Transactional
    public void generarComisionVentaAutomatica(Operacion operacion) {
        if (operacion == null || operacion.getId() == null) {
            return;
        }

        Operacion opBloqueada = operacionRepository.findByIdWithLock(operacion.getId())
                .orElse(operacion);

        if (comisionRepository.existsByOperacionId(opBloqueada.getId())) {
            log.info("Operación ID={} ya cuenta con una comisión registrada. Se omite duplicado.", opBloqueada.getId());
            return;
        }

        Comision comision = construirComisionVenta(opBloqueada);
        comision = comisionRepository.save(comision);

        log.info("Comisión de venta ID={} generada automáticamente para operación ID={}",
                comision.getId(), opBloqueada.getId());
    }

    /**
     * Generación automática de comisión por alquiler al transicionar a 'Activo'.
     * Serializa la transacción bloqueando la fila del contrato para evitar duplicados concurrentes.
     */
    @Transactional
    public void generarComisionAlquilerAutomatica(Alquiler alquiler) {
        if (alquiler == null || alquiler.getId() == null) {
            return;
        }

        Alquiler alqBloqueado = alquilerRepository.findByIdWithLock(alquiler.getId())
                .orElse(alquiler);

        if (comisionRepository.existsByAlquilerId(alqBloqueado.getId())) {
            log.info("Alquiler ID={} ya cuenta con una comisión registrada. Se omite duplicado.", alqBloqueado.getId());
            return;
        }

        Comision comision = construirComisionAlquiler(alqBloqueado);
        comision = comisionRepository.save(comision);

        log.info("Comisión de alquiler ID={} generada automáticamente para contrato ID={}",
                comision.getId(), alqBloqueado.getId());
    }

    /**
     * Maneja la cancelación de una operación de venta.
     * Si la comisión asociada se encuentra 'Pendiente', se cancela.
     * Si ya se encuentra 'Pagada', se conserva y se reporta en logs la necesidad de intervención administrativa.
     */
    @Transactional
    public void manejarCancelacionOperacion(Integer operacionId) {
        Optional<Comision> opt = comisionRepository.findByOperacionId(operacionId);
        if (opt.isPresent()) {
            Comision c = opt.get();
            if ("Pendiente".equalsIgnoreCase(c.getEstado())) {
                c.setEstado("Cancelada");
                comisionRepository.save(c);
                log.info("Comisión ID={} cancelada automáticamente debido a cancelación de operación ID={}",
                        c.getId(), operacionId);
            } else if ("Pagada".equalsIgnoreCase(c.getEstado())) {
                log.warn("Operación ID={} cancelada pero su comisión ID={} ya está PAGADA. " +
                        "Se conserva intacta; requiere intervención administrativa.", operacionId, c.getId());
            }
        }
    }

    /**
     * Registra el pago de una comisión (exclusivo para ADMIN).
     */
    @Transactional
    public ComisionResponseDTO pagarComision(Integer id, ComisionPagarDTO dto, Usuario usuarioActual) {
        if (!"ADMIN".equalsIgnoreCase(usuarioActual.getRol())) {
            throw new AccessDeniedException("Solo un administrador puede registrar pagos de comisiones.");
        }

        Comision comision = comisionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comisión no encontrada con ID: " + id));

        if ("Pagada".equalsIgnoreCase(comision.getEstado())) {
            throw new IllegalStateException("La comisión ID=" + id + " ya se encuentra pagada.");
        }

        if ("Cancelada".equalsIgnoreCase(comision.getEstado())) {
            throw new IllegalStateException("No se puede pagar una comisión que se encuentra cancelada.");
        }

        LocalDate fechaPago = (dto != null && dto.getFechaPago() != null) ? dto.getFechaPago() : LocalDate.now();
        comision.setEstado("Pagada");
        comision.setFechaPago(fechaPago);

        comision = comisionRepository.save(comision);
        log.info("Comisión ID={} registrada como PAGADA con fecha {} por admin ID={}",
                comision.getId(), fechaPago, usuarioActual.getId());

        return new ComisionResponseDTO(comision);
    }

    /**
     * Cancela una comisión pendiente (exclusivo para ADMIN).
     */
    @Transactional
    public ComisionResponseDTO cancelarComision(Integer id, Usuario usuarioActual) {
        if (!"ADMIN".equalsIgnoreCase(usuarioActual.getRol())) {
            throw new AccessDeniedException("Solo un administrador puede cancelar comisiones.");
        }

        Comision comision = comisionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comisión no encontrada con ID: " + id));

        if ("Pagada".equalsIgnoreCase(comision.getEstado())) {
            throw new IllegalStateException("No se puede cancelar una comisión que ya ha sido pagada (ID=" + id + ").");
        }

        comision.setEstado("Cancelada");
        comision = comisionRepository.save(comision);
        log.info("Comisión ID={} cancelada por admin ID={}", comision.getId(), usuarioActual.getId());

        return new ComisionResponseDTO(comision);
    }

    /**
     * Elimina físicamente una comisión (exclusivo para ADMIN).
     * Solo permitido si el estado es 'Pendiente' o 'Cancelada'.
     */
    @Transactional
    public void eliminarComision(Integer id, Usuario usuarioActual) {
        if (!"ADMIN".equalsIgnoreCase(usuarioActual.getRol())) {
            throw new AccessDeniedException("Solo un administrador puede eliminar comisiones.");
        }

        Comision comision = comisionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comisión no encontrada con ID: " + id));

        if ("Pagada".equalsIgnoreCase(comision.getEstado())) {
            throw new IllegalStateException("No se puede eliminar una comisión en estado 'Pagada'. Solo se permite eliminar comisiones 'Pendiente' o 'Cancelada'.");
        }

        comisionRepository.delete(comision);
        log.info("Comisión ID={} eliminada por admin ID={}", id, usuarioActual.getId());
    }

    private Comision construirComisionVenta(Operacion operacion) {
        BigDecimal montoBase = operacion.getMonto();
        if (montoBase == null || montoBase.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("El monto de la operación de venta no puede ser negativo o nulo.");
        }

        BigDecimal porcentaje = PORCENTAJE_VENTA;
        BigDecimal montoComision = montoBase.multiply(porcentaje)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        String moneda = operacion.getMoneda() != null ? operacion.getMoneda().trim().toUpperCase() : "USD";
        if (!"USD".equals(moneda) && !"PEN".equals(moneda)) {
            throw new IllegalStateException("Moneda no válida: " + moneda + ". Valores válidos: USD, PEN.");
        }

        Usuario agente = operacion.getAgente();
        if (agente == null) {
            throw new IllegalStateException("La operación ID=" + operacion.getId() + " no tiene un agente responsable asignado.");
        }

        return new Comision(
                "Venta",
                operacion,
                null,
                agente,
                montoBase,
                porcentaje,
                montoComision,
                moneda,
                "Pendiente",
                LocalDate.now()
        );
    }

    private Comision construirComisionAlquiler(Alquiler alquiler) {
        BigDecimal montoBase = alquiler.getMontoMensual();
        if (montoBase == null || montoBase.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("El monto mensual del alquiler no puede ser negativo o nulo.");
        }

        BigDecimal porcentaje = PORCENTAJE_ALQUILER;
        BigDecimal montoComision = montoBase.multiply(porcentaje)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        String moneda = alquiler.getMoneda() != null ? alquiler.getMoneda().trim().toUpperCase() : "PEN";
        if (!"USD".equals(moneda) && !"PEN".equals(moneda)) {
            throw new IllegalStateException("Moneda no válida: " + moneda + ". Valores válidos: USD, PEN.");
        }

        if (alquiler.getPropiedad() == null || alquiler.getPropiedad().getAgente() == null) {
            throw new IllegalStateException("La propiedad asociada al alquiler ID=" + alquiler.getId() + " no tiene un agente responsable asignado.");
        }
        Usuario agente = alquiler.getPropiedad().getAgente();

        return new Comision(
                "Alquiler",
                null,
                alquiler,
                agente,
                montoBase,
                porcentaje,
                montoComision,
                moneda,
                "Pendiente",
                LocalDate.now()
        );
    }

    private void validarAcceso(Comision comision, Usuario usuarioActual) {
        if ("AGENTE".equalsIgnoreCase(usuarioActual.getRol())) {
            if (comision.getAgente() == null || !comision.getAgente().getId().equals(usuarioActual.getId())) {
                throw new AccessDeniedException("Acceso denegado: no cuenta con permisos para acceder a esta comisión.");
            }
        }
    }
}
