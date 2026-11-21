package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.TicketRequest;
import com.inmobiliaria.backend.dto.TicketUpdateRequest;
import com.inmobiliaria.backend.model.EstadoTicket;
import com.inmobiliaria.backend.model.Prioridad;
import com.inmobiliaria.backend.model.Ticket;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.EstadoTicketRepository;
import com.inmobiliaria.backend.repository.PrioridadRepository;
import com.inmobiliaria.backend.repository.TicketRepository;
import com.inmobiliaria.backend.repository.UsuarioRepository;
import com.inmobiliaria.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Suite de pruebas de integración para el módulo de Gestión de Incidencias ITIL.
 * Valida:
 *   - Catálogos de prioridades y estados ITIL.
 *   - Seguridad y autenticación JWT (401 en anónimo).
 *   - Control de acceso basado en roles (RBAC): ADMIN vs AGENTE.
 *   - Aislamiento de tickets para agentes.
 *   - Creación de ticket con cálculo automático de SLA y código INC-AAAA-XXXX.
 *   - Validaciones de entrada (400 Bad Request).
 *   - Actualización de estado y resolución restringida a ADMIN (403 para AGENTE).
 *   - Eliminación restringida a ADMIN.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class TicketControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private PrioridadRepository prioridadRepository;

    @Autowired
    private EstadoTicketRepository estadoTicketRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    private String tokenAdmin;
    private String tokenAgente;
    private Usuario admin;
    private Usuario agente;
    private Prioridad prioridadCritica;
    private Prioridad prioridadBaja;

    @BeforeEach
    void setUp() {
        admin = usuarioRepository.findByEmail("admin@inmobiliaria.com").orElseThrow();
        agente = usuarioRepository.findByEmail("juan.perez@inmobiliaria.com").orElseThrow();
        tokenAdmin = jwtService.generateToken(admin);
        tokenAgente = jwtService.generateToken(agente);

        prioridadCritica = prioridadRepository.findAll().stream()
                .filter(p -> p.getSlaHoras() == 2)
                .findFirst().orElseThrow();
        prioridadBaja = prioridadRepository.findAll().stream()
                .filter(p -> p.getSlaHoras() == 72)
                .findFirst().orElseThrow();
    }

    // =========================================================
    // 1. SEGURIDAD Y ACCESO ANÓNIMO
    // =========================================================

    @Test
    @DisplayName("TICKETS 1: GET /api/tickets sin token JWT devuelve 401 Unauthorized")
    void test1_listarTicketsSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TICKETS 2: POST /api/tickets sin token JWT devuelve 401 Unauthorized")
    void test2_crearTicketSinTokenDevuelve401() throws Exception {
        TicketRequest request = new TicketRequest();
        request.setTitulo("Fallo no autorizado");
        request.setDescripcion("Intento sin token");
        request.setTipoIncidente("Software");
        request.setPrioridadId(prioridadCritica.getId());

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // 2. CATÁLOGOS ITIL
    // =========================================================

    @Test
    @DisplayName("TICKETS 3: GET /api/tickets/catalogos/prioridades con token devuelve 4 prioridades con SLA")
    void test3_listarPrioridadesDevuelveCatalogoCompleto() throws Exception {
        mockMvc.perform(get("/api/tickets/catalogos/prioridades")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))))
                .andExpect(jsonPath("$[*].nombre", hasItems("P1 - Crítica", "P2 - Alta", "P3 - Media", "P4 - Baja")))
                .andExpect(jsonPath("$[*].slaHoras", hasItems(2, 8, 24, 72)));
    }

    @Test
    @DisplayName("TICKETS 4: GET /api/tickets/catalogos/estados con token devuelve estados del flujo ITIL")
    void test4_listarEstadosDevuelveFlujoCompleto() throws Exception {
        mockMvc.perform(get("/api/tickets/catalogos/estados")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))))
                .andExpect(jsonPath("$[*].nombre", hasItems("Abierto", "En Proceso", "En Espera", "Resuelto", "Cerrado")));
    }

    // =========================================================
    // 3. CONSULTAS Y AISLAMIENTO RBAC
    // =========================================================

    @Test
    @DisplayName("TICKETS 5: ADMIN lista todos los tickets del sistema paginados")
    void test5_adminListaTodosLosTickets() throws Exception {
        mockMvc.perform(get("/api/tickets?page=0&size=10")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", notNullValue()))
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)));
    }

    @Test
    @DisplayName("TICKETS 6: AGENTE ve únicamente los tickets reportados por él (aislamiento de datos)")
    void test6_agenteVeSoloSusPropiosTickets() throws Exception {
        mockMvc.perform(get("/api/tickets?page=0&size=20")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].usuarioReportaId", everyItem(is(agente.getId()))));
    }

    // =========================================================
    // 4. CREACIÓN Y VALIDACIONES ITIL
    // =========================================================

    @Test
    @DisplayName("TICKETS 7: POST /api/tickets con datos válidos crea ticket con SLA y código INC-AAAA-XXXX")
    void test7_crearTicketExitosoCalculaSlaYGeneraCodigo() throws Exception {
        TicketRequest request = new TicketRequest();
        request.setTitulo("Error al cargar comprobante de pago");
        request.setDescripcion("El sistema arroja error al adjuntar archivo PDF de comprobante en contratos de alquiler.");
        request.setTipoIncidente("Software");
        request.setPrioridadId(prioridadCritica.getId());

        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.codigo", matchesPattern("^INC-\\d{4}-\\d{4}$")))
                .andExpect(jsonPath("$.titulo").value("Error al cargar comprobante de pago"))
                .andExpect(jsonPath("$.estadoNombre").value("Abierto"))
                .andExpect(jsonPath("$.prioridadNombre").value("P1 - Crítica"))
                .andExpect(jsonPath("$.slaHoras").value(2))
                .andExpect(jsonPath("$.usuarioReportaId").value(agente.getId()))
                .andExpect(jsonPath("$.usuarioReportaNombre").value(agente.getNombre()))
                .andExpect(jsonPath("$.fechaLimiteSla").isNotEmpty());
    }

    @Test
    @DisplayName("TICKETS 8: POST /api/tickets con tipo de incidente inválido devuelve 400 Bad Request")
    void test8_crearTicketTipoInvalidoDevuelve400() throws Exception {
        TicketRequest request = new TicketRequest();
        request.setTitulo("Incidente con tipo inexistente");
        request.setDescripcion("Descripción del fallo");
        request.setTipoIncidente("TipoDesconocidoQueNoCumplePattern");
        request.setPrioridadId(prioridadBaja.getId());

        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TICKETS 9: POST /api/tickets con título en blanco devuelve 400 Bad Request")
    void test9_crearTicketTituloEnBlancoDevuelve400() throws Exception {
        TicketRequest request = new TicketRequest();
        request.setTitulo("   ");
        request.setDescripcion("Descripción sin título válido");
        request.setTipoIncidente("Operativo");
        request.setPrioridadId(prioridadBaja.getId());

        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // 5. ACTUALIZACIÓN, RESOLUCIÓN Y CONTROL RBAC
    // =========================================================

    @Test
    @DisplayName("TICKETS 10: ADMIN actualiza estado a 'En Proceso', asigna técnico y guarda resolución")
    void test10_adminActualizaEstadoYResolucion() throws Exception {
        // Obtenemos un ticket existente
        Ticket ticket = ticketRepository.findAll().get(0);
        EstadoTicket estadoEnProceso = estadoTicketRepository.findByNombreIgnoreCase("En Proceso").orElseThrow();

        TicketUpdateRequest request = new TicketUpdateRequest();
        request.setEstadoId(estadoEnProceso.getId());
        request.setUsuarioAsignadoId(admin.getId());
        request.setResolucion("Se procedió a revisar logs del servidor y diagnosticar la falla.");

        mockMvc.perform(put("/api/tickets/" + ticket.getId())
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId()))
                .andExpect(jsonPath("$.estadoNombre").value("En Proceso"))
                .andExpect(jsonPath("$.usuarioAsignadoId").value(admin.getId()))
                .andExpect(jsonPath("$.resolucion").value("Se procedió a revisar logs del servidor y diagnosticar la falla."));
    }

    @Test
    @DisplayName("TICKETS 11: AGENTE intenta modificar ticket mediante PUT y recibe 403 Forbidden")
    void test11_agenteIntentaModificarTicketDevuelve403() throws Exception {
        Ticket ticket = ticketRepository.findAll().get(0);

        TicketUpdateRequest request = new TicketUpdateRequest();
        request.setTitulo("Intento no autorizado de modificación");

        mockMvc.perform(put("/api/tickets/" + ticket.getId())
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TICKETS 12: AGENTE intenta eliminar ticket mediante DELETE y recibe 403 Forbidden")
    void test12_agenteIntentaEliminarTicketDevuelve403() throws Exception {
        Ticket ticket = ticketRepository.findAll().get(0);

        mockMvc.perform(delete("/api/tickets/" + ticket.getId())
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TICKETS 13: ADMIN elimina ticket exitosamente devolviendo 204 No Content")
    void test13_adminEliminaTicketDevuelve204() throws Exception {
        // Crear un ticket temporal para eliminarlo
        Ticket ticket = new Ticket();
        ticket.setCodigo("INC-9999-9999");
        ticket.setTitulo("Ticket para prueba de eliminación");
        ticket.setDescripcion("Será eliminado por el admin");
        ticket.setTipoIncidente("Operativo");
        ticket.setPrioridad(prioridadBaja);
        ticket.setEstado(estadoTicketRepository.findByNombreIgnoreCase("Abierto").orElseThrow());
        ticket.setUsuarioReporta(admin);
        ticket.setFechaLimiteSla(java.time.LocalDateTime.now().plusHours(72));
        Ticket guardado = ticketRepository.save(ticket);

        mockMvc.perform(delete("/api/tickets/" + guardado.getId())
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
    }
}
