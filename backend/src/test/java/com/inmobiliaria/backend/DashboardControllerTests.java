package com.inmobiliaria.backend;

import com.inmobiliaria.backend.model.Contacto;
import com.inmobiliaria.backend.model.SolicitudVisita;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.ContactoRepository;
import com.inmobiliaria.backend.repository.SolicitudVisitaRepository;
import com.inmobiliaria.backend.repository.UsuarioRepository;
import com.inmobiliaria.backend.security.JwtService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.DisplayName.class)
public class DashboardControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ContactoRepository contactoRepository;

    @Autowired
    private SolicitudVisitaRepository solicitudVisitaRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String tokenAdmin;
    private String tokenAgenteJuan;
    private String tokenAgenteCarlos;
    private String tokenAgenteMaria;

    @BeforeEach
    void setUp() {
        Usuario admin = usuarioRepository.findByEmail("admin@inmobiliaria.com").orElseThrow();
        Usuario agenteJuan = usuarioRepository.findByEmail("juan.perez@inmobiliaria.com").orElseThrow();
        Usuario agenteCarlos = usuarioRepository.findByEmail("carlos.mendoza@inmobiliaria.com").orElseThrow();
        Usuario agenteMaria = usuarioRepository.findByEmail("maria.sanchez@inmobiliaria.com").orElseThrow();

        tokenAdmin = jwtService.generateToken(admin);
        tokenAgenteJuan = jwtService.generateToken(agenteJuan);
        tokenAgenteCarlos = jwtService.generateToken(agenteCarlos);
        tokenAgenteMaria = jwtService.generateToken(agenteMaria);

        prepararEstadoEsperado(agenteJuan.getId());
    }

    /**
     * Las aserciones de esta clase asumen el estado que dejan ContactoControllerTests
     * (contacto 6 reasignado a Juan Pérez) y SolicitudVisitaControllerTests (visita 1
     * en estado Confirmada). Se fija ese estado aquí para que el resultado no dependa
     * del orden en que se ejecutan las clases de prueba. La escritura va al Master y
     * se espera a que la Replica la refleje, porque el dashboard lee de la Replica.
     */
    private void prepararEstadoEsperado(Integer juanId) {
        TransactionTemplate escritura = new TransactionTemplate(transactionManager);
        escritura.executeWithoutResult(status -> {
            Contacto contacto = contactoRepository.findById(6).orElseThrow();
            if (contacto.getAgente() == null || !juanId.equals(contacto.getAgente().getId())) {
                contacto.setAgente(usuarioRepository.getReferenceById(juanId));
                contactoRepository.save(contacto);
            }
            SolicitudVisita visita = solicitudVisitaRepository.findById(1).orElseThrow();
            if (!"Confirmada".equals(visita.getEstado())) {
                visita.setEstado("Confirmada");
                solicitudVisitaRepository.save(visita);
            }
        });

        TransactionTemplate lectura = new TransactionTemplate(transactionManager);
        lectura.setReadOnly(true);
        for (int intento = 0; intento < 50; intento++) {
            Boolean replicado = lectura.execute(status ->
                    juanId.equals(contactoRepository.findById(6).orElseThrow().getAgente().getId())
                            && "Confirmada".equals(solicitudVisitaRepository.findById(1).orElseThrow().getEstado()));
            if (Boolean.TRUE.equals(replicado)) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    @Test
    @DisplayName("01. GET /api/dashboard/admin - Éxito con rol ADMIN y verificación de datos reales")
    void testAdminDashboard_Success() throws Exception {
        mockMvc.perform(get("/api/dashboard/admin")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                // Catálogo de propiedades
                .andExpect(jsonPath("$.propiedadTotal", is(12)))
                .andExpect(jsonPath("$.propiedadDisponible", is(9)))
                .andExpect(jsonPath("$.propiedadReservada", is(1)))
                .andExpect(jsonPath("$.propiedadVendida", is(1)))
                .andExpect(jsonPath("$.propiedadAlquilada", is(1)))
                // Ventas concretadas y segregación de moneda
                .andExpect(jsonPath("$.ventasConcretadasCount", is(1)))
                .andExpect(jsonPath("$.ventasTotalUSD", is(255000.00)))
                .andExpect(jsonPath("$.ventasTotalPEN", is(0.00)))
                .andExpect(jsonPath("$.ventasPipelineCount", is(2)))
                // Alquileres activos y MRR
                .andExpect(jsonPath("$.alquileresActivosCount", is(1)))
                .andExpect(jsonPath("$.alquileresMRR_PEN", is(7500.00)))
                // Comisiones exactas conforme al estado restaurado (2 Pagadas: 1 USD + 1 PEN, 2 Pendientes: USD)
                .andExpect(jsonPath("$.comisionesPagadasUSD", is(7650.00)))
                .andExpect(jsonPath("$.comisionesPagadasPEN", is(7500.00)))
                .andExpect(jsonPath("$.comisionesPendientesUSD", is(7850.00)))
                .andExpect(jsonPath("$.comisionesPendientesPEN", is(0.00)))
                // Personas y actividad
                .andExpect(jsonPath("$.agentesActivos", is(4)))
                .andExpect(jsonPath("$.clientesTotalActivos", is(8)))
                .andExpect(jsonPath("$.ticketsAbiertos", greaterThanOrEqualTo(0)))
                // Ranking de agentes
                .andExpect(jsonPath("$.rankingAgentes", hasSize(4)))
                .andExpect(jsonPath("$.rankingAgentes[0].agenteId", notNullValue()))
                .andExpect(jsonPath("$.rankingAgentes[0].nombre", notNullValue()))
                .andExpect(jsonPath("$.rankingAgentes[0].comisionesGeneradasUSD", notNullValue()))
                // Listas auxiliares
                .andExpect(jsonPath("$.ultimasTransacciones", not(empty())))
                .andExpect(jsonPath("$.proximasVisitas", not(empty())));
    }

    @Test
    @DisplayName("02. GET /api/dashboard/admin - Acceso denegado (403 Forbidden) para rol AGENTE")
    void testAdminDashboard_ForbiddenForAgent() throws Exception {
        mockMvc.perform(get("/api/dashboard/admin")
                        .header("Authorization", "Bearer " + tokenAgenteJuan)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("03. GET /api/dashboard/admin - Acceso no autorizado (401 Unauthorized) sin token")
    void testAdminDashboard_UnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/dashboard/admin")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("04. GET /api/dashboard/admin - Verificación de métricas independientes en ranking")
    void testAdminDashboard_RankingMetricsIndependence() throws Exception {
        mockMvc.perform(get("/api/dashboard/admin")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rankingAgentes[*].nombre", everyItem(notNullValue())))
                .andExpect(jsonPath("$.rankingAgentes[*].ventasConcretadas", everyItem(greaterThanOrEqualTo(0))))
                .andExpect(jsonPath("$.rankingAgentes[*].montoVentasUSD", everyItem(notNullValue())))
                .andExpect(jsonPath("$.rankingAgentes[*].montoVentasPEN", everyItem(notNullValue())))
                .andExpect(jsonPath("$.rankingAgentes[*].comisionesGeneradasUSD", everyItem(notNullValue())))
                .andExpect(jsonPath("$.rankingAgentes[*].comisionesGeneradasPEN", everyItem(notNullValue())));
    }

    @Test
    @DisplayName("05. GET /api/dashboard/agente - Éxito para AGENTE (Carlos Mendoza) y datos personales reales")
    void testAgenteDashboard_SuccessCarlos() throws Exception {
        mockMvc.perform(get("/api/dashboard/agente")
                        .header("Authorization", "Bearer " + tokenAgenteCarlos)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.propiedadesTotal", is(4)))
                .andExpect(jsonPath("$.ventasConcretadasCount", is(1)))
                .andExpect(jsonPath("$.ventasTotalUSD", is(255000.00)))
                .andExpect(jsonPath("$.ventasTotalPEN", is(0.00)))
                .andExpect(jsonPath("$.comisionesPagadasUSD", is(7650.00)))
                .andExpect(jsonPath("$.comisionesPendientesUSD", is(0.00)))
                .andExpect(jsonPath("$.ultimasOperaciones", not(empty())))
                // Separación de agenda: visitas de octubre excluidas de próximas y clasificadas como vencidas
                .andExpect(jsonPath("$.proximasVisitas", hasSize(0)))
                .andExpect(jsonPath("$.visitasVencidasCount", is(1)))
                .andExpect(jsonPath("$.visitasVencidas", hasSize(1)))
                .andExpect(jsonPath("$.visitasVencidas[0].estado", is("Confirmada")));
    }

    @Test
    @DisplayName("06. GET /api/dashboard/agente - Aislamiento de datos y Anti-IDOR (María Sánchez)")
    void testAgenteDashboard_DataIsolationMaria() throws Exception {
        mockMvc.perform(get("/api/dashboard/agente")
                        .header("Authorization", "Bearer " + tokenAgenteMaria)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.propiedadesTotal", is(3)))
                // María no tiene ventas concretadas, pero tiene 1 en pipeline
                .andExpect(jsonPath("$.ventasConcretadasCount", is(0)))
                .andExpect(jsonPath("$.ventasTotalUSD", is(0.00)))
                .andExpect(jsonPath("$.ventasPipelineCount", is(1)))
                // Comisiones de María: 0 pagadas, 2 pendientes ($6,600 venta + $1,250 alquiler = $7,850)
                .andExpect(jsonPath("$.comisionesPagadasUSD", is(0.00)))
                .andExpect(jsonPath("$.comisionesPendientesUSD", is(7850.00)))
                // Alquileres de María: contrato 2 está en estado 'Pendiente', por ende activos = 0
                .andExpect(jsonPath("$.alquileresActivosCount", is(0)))
                // Agenda: visita 2 de María (2026-10-12) clasificada como vencida
                .andExpect(jsonPath("$.proximasVisitas", hasSize(0)))
                .andExpect(jsonPath("$.visitasVencidasCount", is(1)));
    }

    @Test
    @DisplayName("07. GET /api/dashboard/agente - Acceso denegado (403 Forbidden) para ADMIN")
    void testAgenteDashboard_ForbiddenForAdmin() throws Exception {
        mockMvc.perform(get("/api/dashboard/agente")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("08. GET /api/dashboard/agente - Acceso no autorizado (401 Unauthorized) sin token")
    void testAgenteDashboard_UnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/dashboard/agente")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("09. GET /api/dashboard/agente - Atribución de clientes y contactos para Juan Pérez")
    void testAgenteDashboard_AtribucionJuan() throws Exception {
        mockMvc.perform(get("/api/dashboard/agente")
                        .header("Authorization", "Bearer " + tokenAgenteJuan)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientesActivos", is(2)))
                .andExpect(jsonPath("$.contactosTotal", is(3)))
                .andExpect(jsonPath("$.visitasPendientes", is(1)))
                .andExpect(jsonPath("$.visitasConfirmadas", is(1)))
                // Agenda: visitas 1 y 6 de Juan son de octubre, deben estar en vencidas y no en próximas
                .andExpect(jsonPath("$.proximasVisitas", hasSize(0)))
                .andExpect(jsonPath("$.visitasVencidasCount", is(2)))
                .andExpect(jsonPath("$.visitasVencidas", hasSize(2)));
    }

    @Test
    @DisplayName("10. GET /api/dashboard/agente - Orden cronológico y separación estricta de visitas vencidas")
    void testAgenteDashboard_AgendaVisitasSeparation() throws Exception {
        mockMvc.perform(get("/api/dashboard/agente")
                        .header("Authorization", "Bearer " + tokenAgenteJuan)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                // Visitas vencidas de Juan deben estar en orden cronológico ascendente (2026-10-10 antes de 2026-10-18)
                .andExpect(jsonPath("$.visitasVencidas[0].fechaPreferida", is("2026-10-10")))
                .andExpect(jsonPath("$.visitasVencidas[0].estado", is("Confirmada")))
                .andExpect(jsonPath("$.visitasVencidas[1].fechaPreferida", is("2026-10-18")))
                .andExpect(jsonPath("$.visitasVencidas[1].estado", is("Pendiente")));
    }
}
