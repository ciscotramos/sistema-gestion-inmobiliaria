package com.inmobiliaria.backend.service;

import com.inmobiliaria.backend.dto.*;
import com.inmobiliaria.backend.model.*;
import com.inmobiliaria.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Servicio de negocio para los módulos de Dashboard Gerencial (ADMIN)
 * y Dashboard Personal (AGENTE).
 *
 * Todas las operaciones de consulta están anotadas con @Transactional(readOnly = true),
 * lo que dirige automáticamente la ejecución a la RÉPLICA MySQL (:3307)
 * mediante el RoutingDataSource y LazyConnectionDataSourceProxy.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final PropiedadRepository propiedadRepository;
    private final OperacionRepository operacionRepository;
    private final AlquilerRepository alquilerRepository;
    private final ComisionRepository comisionRepository;
    private final ClienteRepository clienteRepository;
    private final ContactoRepository contactoRepository;
    private final SolicitudVisitaRepository solicitudVisitaRepository;
    private final TicketRepository ticketRepository;
    private final UsuarioRepository usuarioRepository;

    public DashboardService(
            PropiedadRepository propiedadRepository,
            OperacionRepository operacionRepository,
            AlquilerRepository alquilerRepository,
            ComisionRepository comisionRepository,
            ClienteRepository clienteRepository,
            ContactoRepository contactoRepository,
            SolicitudVisitaRepository solicitudVisitaRepository,
            TicketRepository ticketRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.propiedadRepository = propiedadRepository;
        this.operacionRepository = operacionRepository;
        this.alquilerRepository = alquilerRepository;
        this.comisionRepository = comisionRepository;
        this.clienteRepository = clienteRepository;
        this.contactoRepository = contactoRepository;
        this.solicitudVisitaRepository = solicitudVisitaRepository;
        this.ticketRepository = ticketRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Genera el consolidado gerencial para el rol ADMIN.
     * Consulta masiva ejecutada en la réplica MySQL.
     */
    public DashboardAdminDTO obtenerDashboardAdmin() {
        log.info("Generando Dashboard Gerencial ADMIN desde la réplica MySQL");
        DashboardAdminDTO dto = new DashboardAdminDTO();

        // 1. Catálogo de Propiedades
        dto.setPropiedadTotal(propiedadRepository.countTotal());
        dto.setPropiedadDisponible(propiedadRepository.countByEstado("Disponible"));
        dto.setPropiedadReservada(propiedadRepository.countByEstado("Reservado"));
        dto.setPropiedadVendida(propiedadRepository.countByEstado("Vendido"));
        dto.setPropiedadAlquilada(propiedadRepository.countByEstado("Alquilado"));
        dto.setPropiedadInactiva(propiedadRepository.countByEstado("Inactivo"));

        // 2. Operaciones de Venta (Volumen Bruto de Ventas - GTV)
        dto.setVentasConcretadasCount(operacionRepository.countVentasConcretadas());
        dto.setVentasTotalUSD(operacionRepository.sumVentasConcretadasByMoneda("USD"));
        dto.setVentasTotalPEN(operacionRepository.sumVentasConcretadasByMoneda("PEN"));
        dto.setVentasPipelineCount(operacionRepository.countVentasPipeline());

        // 3. Alquileres Activos (Flujo Mensual Recurrente - MRR)
        dto.setAlquileresActivosCount(alquilerRepository.countAlquileresActivos());
        dto.setAlquileresMRR_USD(alquilerRepository.sumMRRByMoneda("USD"));
        dto.setAlquileresMRR_PEN(alquilerRepository.sumMRRByMoneda("PEN"));

        // 4. Comisiones Inmobiliarias (Segregación estricta USD / PEN)
        dto.setComisionesPagadasUSD(comisionRepository.sumByEstadoAndMoneda("Pagada", "USD"));
        dto.setComisionesPagadasPEN(comisionRepository.sumByEstadoAndMoneda("Pagada", "PEN"));
        dto.setComisionesPendientesUSD(comisionRepository.sumByEstadoAndMoneda("Pendiente", "USD"));
        dto.setComisionesPendientesPEN(comisionRepository.sumByEstadoAndMoneda("Pendiente", "PEN"));

        // 5. Directorio de Personas
        dto.setAgentesActivos(usuarioRepository.countAgentesActivos());
        dto.setClientesTotalActivos(clienteRepository.countByEstadoIgnoreCase("Activo"));
        dto.setClientesSinAsignar(clienteRepository.countActivosSinAsignar());

        // 6. Actividad y Operaciones
        dto.setContactosPendientes(contactoRepository.countByEstadoIgnoreCase("Pendiente"));
        dto.setVisitasPendientes(solicitudVisitaRepository.countByEstadoIgnoreCase("Pendiente"));
        dto.setVisitasRealizadas(solicitudVisitaRepository.countByEstadoIgnoreCase("Realizada"));
        dto.setTicketsAbiertos(ticketRepository.countTicketsAbiertos());

        // 7. Ranking de Agentes (Métricas objetivas independientes)
        List<Usuario> agentes = usuarioRepository.findByRolAndEstado("AGENTE", "Activo");
        List<RankingAgenteDTO> ranking = new ArrayList<>();
        for (Usuario ag : agentes) {
            long ventas = operacionRepository.countVentasConcretadasByAgente(ag.getId());
            BigDecimal montoUSD = operacionRepository.sumVentasConcretadasByMonedaAndAgente("USD", ag.getId());
            BigDecimal montoPEN = operacionRepository.sumVentasConcretadasByMonedaAndAgente("PEN", ag.getId());
            long alquileres = alquilerRepository.countAlquileresActivosByAgente(ag.getId());
            long clientes = clienteRepository.countActivosByAgente(ag.getId());
            long visitas = solicitudVisitaRepository.countByAgenteIdAndEstado(ag.getId(), "Realizada");
            BigDecimal comisUSD = comisionRepository.sumGeneradasByMonedaAndAgente("USD", ag.getId());
            BigDecimal comisPEN = comisionRepository.sumGeneradasByMonedaAndAgente("PEN", ag.getId());

            ranking.add(new RankingAgenteDTO(
                    ag.getId(),
                    ag.getNombre(),
                    ag.getEmail(),
                    ag.getCargo(),
                    ventas,
                    montoUSD,
                    montoPEN,
                    alquileres,
                    clientes,
                    visitas,
                    comisUSD,
                    comisPEN
            ));
        }
        // Orden predeterminado: mayor comisiones generadas en USD, luego mayor ventas
        ranking.sort((a, b) -> {
            int cmp = b.getComisionesGeneradasUSD().compareTo(a.getComisionesGeneradasUSD());
            if (cmp != 0) return cmp;
            return Long.compare(b.getVentasConcretadas(), a.getVentasConcretadas());
        });
        dto.setRankingAgentes(ranking);

        // 8. Últimas Transacciones (5 más recientes combinando ventas y alquileres)
        List<UltimaTransaccionDTO> transacciones = new ArrayList<>();
        List<Operacion> ultOps = operacionRepository.findTopRecentOrderByFechaDesc(PageRequest.of(0, 5));
        for (Operacion op : ultOps) {
            transacciones.add(new UltimaTransaccionDTO(
                    "Venta",
                    op.getPropiedad() != null ? op.getPropiedad().getTitulo() : "Propiedad #" + op.getId(),
                    op.getEstado(),
                    op.getMonto(),
                    op.getMoneda(),
                    op.getFecha(),
                    op.getAgente() != null ? op.getAgente().getNombre() : "Sin asignar"
            ));
        }
        List<Alquiler> ultAlqs = alquilerRepository.findTopRecentOrderByFechaInicioDesc(PageRequest.of(0, 5));
        for (Alquiler alq : ultAlqs) {
            String agenteNombre = (alq.getPropiedad() != null && alq.getPropiedad().getAgente() != null)
                    ? alq.getPropiedad().getAgente().getNombre()
                    : "Sin asignar";
            transacciones.add(new UltimaTransaccionDTO(
                    "Alquiler",
                    alq.getPropiedad() != null ? alq.getPropiedad().getTitulo() : "Propiedad #" + alq.getId(),
                    alq.getEstado(),
                    alq.getMontoMensual(),
                    alq.getMoneda(),
                    alq.getFechaInicio(),
                    agenteNombre
            ));
        }
        transacciones.sort(Comparator.comparing(UltimaTransaccionDTO::getFecha, Comparator.nullsLast(Comparator.reverseOrder())));
        if (transacciones.size() > 5) {
            transacciones = transacciones.subList(0, 5);
        }
        dto.setUltimasTransacciones(transacciones);

        // 9. Próximas Visitas (5 citas más próximas pendientes o confirmadas)
        List<SolicitudVisita> ultVisitas = solicitudVisitaRepository.findTopProximasVisitas(PageRequest.of(0, 5));
        List<ProximaVisitaDTO> proximasVisitas = new ArrayList<>();
        for (SolicitudVisita v : ultVisitas) {
            String clienteNombre = v.getCliente() != null
                    ? (v.getCliente().getNombre() + (v.getCliente().getApellido() != null ? " " + v.getCliente().getApellido() : "")).trim()
                    : "Cliente anónimo";
            String propTitulo = v.getPropiedad() != null ? v.getPropiedad().getTitulo() : "Propiedad #" + v.getId();
            String agenteNombre = v.getAgente() != null ? v.getAgente().getNombre() : "Sin asignar";

            proximasVisitas.add(new ProximaVisitaDTO(
                    v.getId(),
                    clienteNombre,
                    propTitulo,
                    v.getFechaPreferida(),
                    v.getFranjaHoraria(),
                    v.getEstado(),
                    agenteNombre
            ));
        }
        dto.setProximasVisitas(proximasVisitas);

        return dto;
    }

    /**
     * Genera el consolidado personal exclusivo para el rol AGENTE.
     * Consulta masiva ejecutada en la réplica MySQL (:3307).
     * Aislamiento estricto: solo computa registros vinculados al agente autenticado.
     */
    public DashboardAgenteDTO obtenerDashboardAgente(Integer agenteId) {
        log.info("Generando Dashboard Personal para agente ID={} desde la réplica MySQL", agenteId);
        DashboardAgenteDTO dto = new DashboardAgenteDTO();

        // 1. Propiedades Asignadas
        dto.setPropiedadesTotal(propiedadRepository.countByAgenteId(agenteId));
        dto.setPropiedadesDisponibles(propiedadRepository.countByAgenteIdAndEstado(agenteId, "Disponible"));
        dto.setPropiedadesReservadas(propiedadRepository.countByAgenteIdAndEstado(agenteId, "Reservado"));
        dto.setPropiedadesVendidas(propiedadRepository.countByAgenteIdAndEstado(agenteId, "Vendido"));
        dto.setPropiedadesAlquiladas(propiedadRepository.countByAgenteIdAndEstado(agenteId, "Alquilado"));
        dto.setPropiedadesInactivas(propiedadRepository.countByAgenteIdAndEstado(agenteId, "Inactivo"));

        // 2. Clientes Asignados Activos
        dto.setClientesActivos(clienteRepository.countActivosByAgente(agenteId));

        // 3. Contactos
        dto.setContactosTotal(contactoRepository.countByAgenteId(agenteId));
        dto.setContactosPendientes(contactoRepository.countByAgenteIdAndEstado(agenteId, "Pendiente"));
        long atendidos = contactoRepository.countByAgenteIdAndEstado(agenteId, "Atendido");
        long convertidos = contactoRepository.countByAgenteIdAndEstado(agenteId, "Convertido");
        dto.setContactosAtendidos(atendidos + convertidos);

        // 4. Visitas
        dto.setVisitasPendientes(solicitudVisitaRepository.countByAgenteIdAndEstado(agenteId, "Pendiente"));
        dto.setVisitasConfirmadas(solicitudVisitaRepository.countByAgenteIdAndEstado(agenteId, "Confirmada"));
        dto.setVisitasRealizadas(solicitudVisitaRepository.countByAgenteIdAndEstado(agenteId, "Realizada"));

        // 5. Ventas Concretadas y Pipeline
        dto.setVentasConcretadasCount(operacionRepository.countVentasConcretadasByAgente(agenteId));
        dto.setVentasTotalUSD(operacionRepository.sumVentasConcretadasByMonedaAndAgente("USD", agenteId));
        dto.setVentasTotalPEN(operacionRepository.sumVentasConcretadasByMonedaAndAgente("PEN", agenteId));
        dto.setVentasPipelineCount(operacionRepository.countVentasPipelineByAgente(agenteId));

        // 6. Alquileres Activos (Atribución vía propiedad.agente.id)
        dto.setAlquileresActivosCount(alquilerRepository.countAlquileresActivosByAgente(agenteId));
        dto.setAlquileresMRR_USD(alquilerRepository.sumMRRByMonedaAndAgente("USD", agenteId));
        dto.setAlquileresMRR_PEN(alquilerRepository.sumMRRByMonedaAndAgente("PEN", agenteId));

        // 7. Comisiones Personales (Segregación dual USD / PEN)
        dto.setComisionesGeneradasUSD(comisionRepository.sumGeneradasByMonedaAndAgente("USD", agenteId));
        dto.setComisionesGeneradasPEN(comisionRepository.sumGeneradasByMonedaAndAgente("PEN", agenteId));
        dto.setComisionesPagadasUSD(comisionRepository.sumByEstadoAndMonedaAndAgente("Pagada", "USD", agenteId));
        dto.setComisionesPagadasPEN(comisionRepository.sumByEstadoAndMonedaAndAgente("Pagada", "PEN", agenteId));
        dto.setComisionesPendientesUSD(comisionRepository.sumByEstadoAndMonedaAndAgente("Pendiente", "USD", agenteId));
        dto.setComisionesPendientesPEN(comisionRepository.sumByEstadoAndMonedaAndAgente("Pendiente", "PEN", agenteId));

        // 8. Tickets de soporte abiertos reportados por el agente
        dto.setMisTicketsAbiertos(ticketRepository.countTicketsAbiertosByUsuarioReportaId(agenteId));

        // 9. Últimas Operaciones Personales (Top 5 combinando operaciones y alquileres)
        List<UltimaTransaccionDTO> transacciones = new ArrayList<>();
        List<Operacion> ops = operacionRepository.findTopRecentByAgenteIdOrderByFechaDesc(agenteId, PageRequest.of(0, 5));
        for (Operacion op : ops) {
            transacciones.add(new UltimaTransaccionDTO(
                    "Venta",
                    op.getPropiedad() != null ? op.getPropiedad().getTitulo() : "Propiedad #" + op.getId(),
                    op.getEstado(),
                    op.getMonto(),
                    op.getMoneda(),
                    op.getFecha(),
                    op.getAgente() != null ? op.getAgente().getNombre() : "Yo"
            ));
        }
        List<Alquiler> alqs = alquilerRepository.findTopRecentByAgenteIdOrderByFechaInicioDesc(agenteId, PageRequest.of(0, 5));
        for (Alquiler alq : alqs) {
            transacciones.add(new UltimaTransaccionDTO(
                    "Alquiler",
                    alq.getPropiedad() != null ? alq.getPropiedad().getTitulo() : "Propiedad #" + alq.getId(),
                    alq.getEstado(),
                    alq.getMontoMensual(),
                    alq.getMoneda(),
                    alq.getFechaInicio(),
                    "Yo"
            ));
        }
        transacciones.sort(Comparator.comparing(UltimaTransaccionDTO::getFecha, Comparator.nullsLast(Comparator.reverseOrder())));
        if (transacciones.size() > 5) {
            transacciones = transacciones.subList(0, 5);
        }
        dto.setUltimasOperaciones(transacciones);

        // 10. Próximas Visitas futuras asignadas al agente (fechaPreferida >= CURRENT_DATE)
        List<SolicitudVisita> visitas = solicitudVisitaRepository.findTopProximasVisitasByAgenteId(agenteId, PageRequest.of(0, 5));
        List<ProximaVisitaDTO> proximasVisitas = new ArrayList<>();
        for (SolicitudVisita v : visitas) {
            String clienteNombre = v.getCliente() != null
                    ? (v.getCliente().getNombre() + (v.getCliente().getApellido() != null ? " " + v.getCliente().getApellido() : "")).trim()
                    : "Cliente anónimo";
            String propTitulo = v.getPropiedad() != null ? v.getPropiedad().getTitulo() : "Propiedad #" + v.getId();

            proximasVisitas.add(new ProximaVisitaDTO(
                    v.getId(),
                    clienteNombre,
                    propTitulo,
                    v.getFechaPreferida(),
                    v.getFranjaHoraria(),
                    v.getEstado(),
                    "Asignada a mí"
            ));
        }
        dto.setProximasVisitas(proximasVisitas);

        // 11. Visitas pendientes/confirmadas vencidas que requieren reprogramación (fechaPreferida < CURRENT_DATE)
        dto.setVisitasVencidasCount(solicitudVisitaRepository.countVisitasVencidasByAgenteId(agenteId));
        List<SolicitudVisita> visitasVencidasList = solicitudVisitaRepository.findTopVisitasVencidasByAgenteId(agenteId, PageRequest.of(0, 5));
        List<ProximaVisitaDTO> visitasVencidas = new ArrayList<>();
        for (SolicitudVisita v : visitasVencidasList) {
            String clienteNombre = v.getCliente() != null
                    ? (v.getCliente().getNombre() + (v.getCliente().getApellido() != null ? " " + v.getCliente().getApellido() : "")).trim()
                    : "Cliente anónimo";
            String propTitulo = v.getPropiedad() != null ? v.getPropiedad().getTitulo() : "Propiedad #" + v.getId();

            visitasVencidas.add(new ProximaVisitaDTO(
                    v.getId(),
                    clienteNombre,
                    propTitulo,
                    v.getFechaPreferida(),
                    v.getFranjaHoraria(),
                    v.getEstado(),
                    "Vencida / Por reprogramar"
            ));
        }
        dto.setVisitasVencidas(visitasVencidas);

        // 11. Contactos recientes asignados pendientes de atención (Top 5)
        List<Contacto> contactos = contactoRepository.findTopRecentPendientesByAgenteId(agenteId, PageRequest.of(0, 5));
        List<ContactoRecienteDTO> contactosRecientes = new ArrayList<>();
        for (Contacto c : contactos) {
            String clienteNombre = c.getCliente() != null
                    ? (c.getCliente().getNombre() + (c.getCliente().getApellido() != null ? " " + c.getCliente().getApellido() : "")).trim()
                    : "Prospecto anónimo";
            String email = c.getCliente() != null ? c.getCliente().getEmail() : null;
            String tel = c.getCliente() != null ? c.getCliente().getTelefono() : null;
            String propTitulo = c.getPropiedad() != null ? c.getPropiedad().getTitulo() : "Consulta General";

            contactosRecientes.add(new ContactoRecienteDTO(
                    c.getId(),
                    clienteNombre,
                    email,
                    tel,
                    propTitulo,
                    c.getTipo(),
                    c.getMensaje(),
                    c.getCreadoEn()
            ));
        }
        dto.setContactosRecientes(contactosRecientes);

        return dto;
    }
}
