package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.AlquilerCreateDTO;
import com.inmobiliaria.backend.dto.ComisionCreateDTO;
import com.inmobiliaria.backend.dto.ComisionPagarDTO;
import com.inmobiliaria.backend.dto.OperacionCreateDTO;
import com.inmobiliaria.backend.dto.OperacionEstadoDTO;
import com.inmobiliaria.backend.model.Alquiler;
import com.inmobiliaria.backend.model.Comision;
import com.inmobiliaria.backend.model.Operacion;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.*;
import com.inmobiliaria.backend.security.JwtService;
import com.inmobiliaria.backend.service.ComisionService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.DisplayName.class)
public class ComisionControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ComisionRepository comisionRepository;

    @Autowired
    private OperacionRepository operacionRepository;

    @Autowired
    private AlquilerRepository alquilerRepository;

    @Autowired
    private PropiedadRepository propiedadRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ComisionService comisionService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String tokenAdmin;
    private String tokenAgente2; // Juan Pérez (sin comisiones semilla)
    private String tokenAgente4; // María Sánchez (posee comisiones semilla 2 y 4)
    private Usuario admin;
    private Usuario agente2;
    private Usuario agente4;

    @BeforeEach
    void setUp() {
        admin = usuarioRepository.findByEmail("admin@inmobiliaria.com").orElseThrow();
        agente2 = usuarioRepository.findByEmail("juan.perez@inmobiliaria.com").orElseThrow();
        agente4 = usuarioRepository.findByEmail("maria.sanchez@inmobiliaria.com").orElseThrow();

        tokenAdmin = jwtService.generateToken(admin);
        tokenAgente2 = jwtService.generateToken(agente2);
        tokenAgente4 = jwtService.generateToken(agente4);
    }

    @AfterEach
    void tearDown() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        tx.execute(status -> {
            // 1. Eliminar comisiones de prueba (id > 4)
            comisionRepository.findAll().stream()
                    .filter(c -> c.getId() != null && c.getId() > 4)
                    .forEach(c -> {
                        try {
                            comisionRepository.delete(c);
                        } catch (Exception ignored) {}
                    });

            // 2. Eliminar operaciones de prueba (id > 3)
            operacionRepository.findAll().stream()
                    .filter(o -> o.getId() != null && o.getId() > 3)
                    .forEach(o -> {
                        try {
                            operacionRepository.delete(o);
                        } catch (Exception ignored) {}
                    });

            // 3. Eliminar alquileres de prueba (id > 3)
            alquilerRepository.findAll().stream()
                    .filter(a -> a.getId() != null && a.getId() > 3)
                    .forEach(a -> {
                        try {
                            alquilerRepository.delete(a);
                        } catch (Exception ignored) {}
                    });

            // 4. Restaurar estado de propiedades 1 y 2
            propiedadRepository.findById(1).ifPresent(p -> {
                p.setEstado("Disponible");
                propiedadRepository.save(p);
            });
            propiedadRepository.findById(2).ifPresent(p -> {
                p.setEstado("Disponible");
                propiedadRepository.save(p);
            });

            return null;
        });
    }

    private <T> T fromMaster(java.util.function.Supplier<T> supplier) {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx.execute(st -> supplier.get());
    }

    // =========================================================================
    // GRUPO 1: CÁLCULOS
    // =========================================================================

    @Test
    @DisplayName("01. Cálculos - Venta de USD 255,000 genera comisión exacta de USD 7,650 (3%)")
    void test01_calculoVentaUSD255k() {
        BigDecimal montoBase = new BigDecimal("255000.00");
        BigDecimal comision = montoBase.multiply(ComisionService.PORCENTAJE_VENTA)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        assertEquals(new BigDecimal("7650.00"), comision);
    }

    @Test
    @DisplayName("02. Cálculos - Alquiler de PEN 7,500 genera comisión exacta de PEN 7,500 (100%)")
    void test02_calculoAlquilerPEN7500() {
        BigDecimal montoBase = new BigDecimal("7500.00");
        BigDecimal comision = montoBase.multiply(ComisionService.PORCENTAJE_ALQUILER)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        assertEquals(new BigDecimal("7500.00"), comision);
    }

    @Test
    @DisplayName("03. Cálculos - Redondeo correcto a dos decimales con HALF_UP")
    void test03_redondeoDosDecimales() {
        BigDecimal venta = new BigDecimal("123456.78"); // 123456.78 * 0.03 = 3703.7034 -> 3703.70
        BigDecimal comisionVenta = venta.multiply(ComisionService.PORCENTAJE_VENTA)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        assertEquals(new BigDecimal("3703.70"), comisionVenta);

        BigDecimal venta2 = new BigDecimal("100055.55"); // 100055.55 * 0.03 = 3001.6665 -> 3001.67
        BigDecimal comisionVenta2 = venta2.multiply(ComisionService.PORCENTAJE_VENTA)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        assertEquals(new BigDecimal("3001.67"), comisionVenta2);
    }

    @Test
    @DisplayName("04. Cálculos - Obtención correcta de agente y moneda de la entidad origen")
    void test04_obtencionAgenteYMoneda() {
        Comision semilla1 = comisionRepository.findById(1).orElseThrow();
        assertEquals(3, semilla1.getAgente().getId());
        assertEquals("USD", semilla1.getMoneda());

        Comision semilla3 = comisionRepository.findById(3).orElseThrow();
        assertEquals(5, semilla3.getAgente().getId());
        assertEquals("PEN", semilla3.getMoneda());
    }

    // =========================================================================
    // GRUPO 2: GENERACIÓN AUTOMÁTICA
    // =========================================================================

    @Test
    @DisplayName("05. Generación automática - Al concretar una venta se genera una comisión en estado 'Pendiente'")
    void test05_generacionAutomaticaAlConcretarVenta() throws Exception {
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("350000.00"), "USD",
                LocalDate.now(), "En negociación", "Prueba auto comisión venta"
        );

        String res = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer opId = objectMapper.readTree(res).get("id").asInt();

        // Cambiar a 'Concretada'
        OperacionEstadoDTO estadoDto = new OperacionEstadoDTO("Concretada", "Venta formalizada en notaría");
        mockMvc.perform(patch("/api/operaciones/" + opId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isOk());

        // Verificar que se creó la comisión asociada
        Comision c = comisionRepository.findByOperacionId(opId).orElse(null);
        assertNotNull(c);
        assertEquals("Venta", c.getTipoOperacion());
        assertEquals(agente2.getId(), c.getAgente().getId());
        assertEquals(new BigDecimal("350000.00"), c.getMontoBase());
        assertEquals(new BigDecimal("3.00"), c.getPorcentaje());
        assertEquals(new BigDecimal("10500.00"), c.getMontoComision());
        assertEquals("USD", c.getMoneda());
        assertEquals("Pendiente", c.getEstado());
        assertEquals(LocalDate.now(), c.getFechaCalculo());
    }

    @Test
    @DisplayName("06. Generación automática - Al activar un alquiler se genera una comisión en estado 'Pendiente'")
    void test06_generacionAutomaticaAlActivarAlquiler() throws Exception {
        AlquilerCreateDTO createDto = new AlquilerCreateDTO(
                1, 1, LocalDate.now(), LocalDate.now().plusYears(1),
                new BigDecimal("2200.00"), "USD", "Activo", "Contrato de prueba auto comision"
        );

        String res = mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer alqId = objectMapper.readTree(res).get("id").asInt();

        Comision c = comisionRepository.findByAlquilerId(alqId).orElse(null);
        assertNotNull(c);
        assertEquals("Alquiler", c.getTipoOperacion());
        assertEquals(agente2.getId(), c.getAgente().getId()); // Agente de la propiedad 1
        assertEquals(new BigDecimal("2200.00"), c.getMontoBase());
        assertEquals(new BigDecimal("100.00"), c.getPorcentaje());
        assertEquals(new BigDecimal("2200.00"), c.getMontoComision());
        assertEquals("USD", c.getMoneda());
        assertEquals("Pendiente", c.getEstado());
    }

    @Test
    @DisplayName("07. Generación automática - Si la transacción falla, se revierte también la comisión")
    void test07_reversionTransaccionalSiFalla() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        try {
            tx.execute(status -> {
                // Crear operacion temporal
                Operacion op = new Operacion(
                        clienteRepository.findById(1).orElseThrow(),
                        propiedadRepository.findById(2).orElseThrow(),
                        agente2,
                        "Venta",
                        new BigDecimal("100000.00"),
                        "USD",
                        LocalDate.now(),
                        "Concretada",
                        "Prueba rollback"
                );
                op = operacionRepository.save(op);
                comisionService.generarComisionVentaAutomatica(op);

                // Provocar excepción intencional para forzar rollback
                throw new RuntimeException("Error forzado para probar rollback de comisión");
            });
        } catch (RuntimeException ex) {
            // Esperado
        }

        // Verificar que no quedó ninguna comisión creada con monto 3000.00
        List<Comision> creadas = comisionRepository.findAll().stream()
                .filter(c -> c.getMontoComision().compareTo(new BigDecimal("3000.00")) == 0)
                .toList();
        assertTrue(creadas.isEmpty(), "La comisión debió revertirse por la transacción fallida");
    }

    @Test
    @DisplayName("08. Generación automática - Repetir una transición a 'Concretada' no crea comisiones duplicadas")
    void test08_repetirTransicionNoCreaDuplicados() throws Exception {
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("200000.00"), "USD",
                LocalDate.now(), "En negociación", "Prueba repetir transicion"
        );

        String res = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer opId = objectMapper.readTree(res).get("id").asInt();

        // 1ra vez a Concretada
        OperacionEstadoDTO estadoDto = new OperacionEstadoDTO("Concretada", "1ra concretada");
        mockMvc.perform(patch("/api/operaciones/" + opId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isOk());

        // 2da vez a Concretada
        mockMvc.perform(patch("/api/operaciones/" + opId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isOk());

        long count = fromMaster(() -> comisionRepository.findAll().stream()
                .filter(c -> c.getOperacion() != null && c.getOperacion().getId().equals(opId))
                .count());
        assertEquals(1, count, "Debe existir exactamente 1 comisión para la operación");
    }

    @Test
    @DisplayName("09. Generación automática - Solicitudes concurrentes no generan dos comisiones para el mismo origen")
    void test09_solicitudesConcurrentesNoGeneranDuplicados() throws Exception {
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("300000.00"), "USD",
                LocalDate.now(), "Concretada", "Prueba concurrencia"
        );

        String res = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer opId = objectMapper.readTree(res).get("id").asInt();
        Operacion operacion = fromMaster(() -> operacionRepository.findById(opId).orElseThrow());

        // Eliminar la comisión que se haya generado al crear para simular carrera concurrente
        fromMaster(() -> {
            comisionRepository.findByOperacionId(opId).ifPresent(c -> comisionRepository.delete(c));
            return null;
        });

        int threads = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(() -> {
                try {
                    latch.await();
                    comisionService.generarComisionVentaAutomatica(operacion);
                } catch (Exception ignored) {}
            }));
        }

        latch.countDown();
        for (Future<?> f : futures) {
            f.get(5, TimeUnit.SECONDS);
        }
        executor.shutdown();

        long count = fromMaster(() -> comisionRepository.findAll().stream()
                .filter(c -> c.getOperacion() != null && c.getOperacion().getId().equals(opId))
                .count());
        assertEquals(1, count, "El mecanismo de bloqueo pesimista debe asegurar exactamente 1 comisión bajo concurrencia");
    }

    // =========================================================================
    // GRUPO 3: GENERACIÓN MANUAL
    // =========================================================================

    @Test
    @DisplayName("10. Generación manual - ADMIN puede crear una comisión válida para una venta concretada")
    void test10_adminPuedeCrearComisionManualValida() throws Exception {
        // Crear operacion concretada sin comision
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("400000.00"), "USD",
                LocalDate.now(), "Concretada", "Prueba manual admin"
        );

        String res = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer opId = objectMapper.readTree(res).get("id").asInt();

        // Borrar comision automatica para probar creacion manual por ADMIN
        comisionRepository.findByOperacionId(opId).ifPresent(c -> comisionRepository.delete(c));

        ComisionCreateDTO manualDto = new ComisionCreateDTO("Venta", opId, null);

        mockMvc.perform(post("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(manualDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.tipoOperacion").value("Venta"))
                .andExpect(jsonPath("$.operacionId").value(opId))
                .andExpect(jsonPath("$.montoBase").value(400000.00))
                .andExpect(jsonPath("$.montoComision").value(12000.00))
                .andExpect(jsonPath("$.porcentaje").value(3.00))
                .andExpect(jsonPath("$.moneda").value("USD"))
                .andExpect(jsonPath("$.estado").value("Pendiente"));
    }

    @Test
    @DisplayName("11. Generación manual - AGENTE recibe HTTP 403 al intentar registrar comisión")
    void test11_agenteRecibe403AlCrearManual() throws Exception {
        ComisionCreateDTO manualDto = new ComisionCreateDTO("Venta", 1, null);

        mockMvc.perform(post("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(manualDto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("12. Generación manual - No se permite crear comisión para una venta no concretada")
    void test12_noPermiteCrearComisionParaVentaNoConcretada() throws Exception {
        // La operacion semilla #3 está 'En negociación'
        ComisionCreateDTO manualDto = new ComisionCreateDTO("Venta", 3, null);

        mockMvc.perform(post("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(manualDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Solo se pueden generar comisiones para operaciones en estado 'Concretada'")));
    }

    @Test
    @DisplayName("13. Generación manual - No se permite crear comisión para un alquiler no activo")
    void test13_noPermiteCrearComisionParaAlquilerNoActivo() throws Exception {
        // Alquiler semilla #3 está 'Finalizado' (no activo)
        ComisionCreateDTO manualDto = new ComisionCreateDTO("Alquiler", null, 3);

        mockMvc.perform(post("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(manualDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Solo se pueden generar comisiones para contratos de alquiler en estado 'Activo'")));
    }

    @Test
    @DisplayName("14. Generación manual - Backend ignora monto, moneda, agente y porcentaje enviados en el request")
    void test14_ignoraMontoMonedaAgentePorcentajeEnRequest() throws Exception {
        // Crear operacion concretada de USD 100,000
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("100000.00"), "USD",
                LocalDate.now(), "Concretada", "Test payload alterado"
        );
        String res = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer opId = objectMapper.readTree(res).get("id").asInt();
        comisionRepository.findByOperacionId(opId).ifPresent(c -> comisionRepository.delete(c));

        // Enviar payload malicioso intentando sobreescribir porcentaje a 10% y monto a 999999 en EUR
        String payloadMalicioso = String.format(
                "{\"tipoOperacion\":\"Venta\",\"operacionId\":%d,\"porcentaje\":10.00,\"montoBase\":999999,\"montoComision\":99999,\"moneda\":\"EUR\",\"agenteId\":1}",
                opId
        );

        mockMvc.perform(post("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadMalicioso))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.montoBase").value(100000.00))
                .andExpect(jsonPath("$.porcentaje").value(3.00))
                .andExpect(jsonPath("$.montoComision").value(3000.00))
                .andExpect(jsonPath("$.moneda").value("USD"))
                .andExpect(jsonPath("$.agenteId").value(agente2.getId()));
    }

    @Test
    @DisplayName("15. Generación manual - No se permite registrar dos comisiones para el mismo origen")
    void test15_noPermiteRegistrarDosComisionesMismoOrigen() throws Exception {
        // Operación #1 ya tiene comision #1
        ComisionCreateDTO manualDto = new ComisionCreateDTO("Venta", 1, null);

        mockMvc.perform(post("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(manualDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Ya existe una comisión registrada para la operación ID=1")));
    }

    // =========================================================================
    // GRUPO 4: CONSULTAS Y SEGURIDAD
    // =========================================================================

    @Test
    @DisplayName("16. Consultas y seguridad - ADMIN visualiza todas las comisiones en el listado")
    void test16_adminVisualizaTodasLasComisiones() throws Exception {
        mockMvc.perform(get("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(4))));
    }

    @Test
    @DisplayName("17. Consultas y seguridad - AGENTE solo visualiza sus propias comisiones en el listado")
    void test17_agenteSoloVisualizaLasPropias() throws Exception {
        // Agente 4 (María Sánchez) posee exactamente las comisiones semilla #2 y #4
        mockMvc.perform(get("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAgente4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].agenteId", everyItem(is(agente4.getId()))));

        // Agente 2 (Juan Pérez) no tiene comisiones semilla iniciales
        mockMvc.perform(get("/api/comisiones")
                        .header("Authorization", "Bearer " + tokenAgente2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("18. Consultas y seguridad - AGENTE no puede consultar por ID una comisión ajena (HTTP 403)")
    void test18_agenteNoPuedeConsultarComisionAjena() throws Exception {
        // Comisión #1 pertenece al Agente 3 (Carlos Mendoza). Agente 2 intenta consultarla.
        mockMvc.perform(get("/api/comisiones/1")
                        .header("Authorization", "Bearer " + tokenAgente2))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("Acceso denegado")));
    }

    @Test
    @DisplayName("19. Consultas y seguridad - Los filtros de búsqueda funcionan correctamente")
    void test19_filtrosFuncionanCorrectamente() throws Exception {
        // Filtrar tipoOperacion=Alquiler y moneda=PEN
        mockMvc.perform(get("/api/comisiones")
                        .param("tipoOperacion", "Alquiler")
                        .param("moneda", "PEN")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(3))
                .andExpect(jsonPath("$.content[0].montoComision").value(7500.00));
    }

    @Test
    @DisplayName("20. Consultas y seguridad - Los resúmenes separan estrictamente USD y PEN")
    void test20_resumenSeparaUSDyPEN() throws Exception {
        mockMvc.perform(get("/api/comisiones/resumen")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usd.moneda").value("USD"))
                .andExpect(jsonPath("$.usd.totalGenerado", greaterThan(0.0)))
                .andExpect(jsonPath("$.usd.totalPagado", greaterThan(0.0)))
                .andExpect(jsonPath("$.usd.totalPendiente", greaterThan(0.0)))
                .andExpect(jsonPath("$.pen.moneda").value("PEN"))
                .andExpect(jsonPath("$.pen.totalGenerado", is(7500.00)))
                .andExpect(jsonPath("$.pen.totalPagado", is(7500.00)))
                .andExpect(jsonPath("$.pen.totalPendiente", is(0.00)));
    }

    // =========================================================================
    // GRUPO 5: PAGOS Y CANCELACIONES
    // =========================================================================

    @Test
    @DisplayName("21. Pagos y cancelaciones - ADMIN puede registrar el pago de una comisión pendiente")
    void test21_adminPuedeRegistrarPago() throws Exception {
        // Crear operación temporal y comisión pendiente de prueba
        Operacion op = fromMaster(() -> operacionRepository.save(new Operacion(
                clienteRepository.findById(1).orElseThrow(),
                propiedadRepository.findById(2).orElseThrow(),
                agente2, "Venta", new BigDecimal("100000.00"), "USD",
                LocalDate.now(), "Concretada", "Test pago 21"
        )));
        Comision comision = fromMaster(() -> comisionRepository.save(new Comision(
                "Venta", op, null, agente2, new BigDecimal("100000.00"),
                new BigDecimal("3.00"), new BigDecimal("3000.00"), "USD",
                "Pendiente", LocalDate.now()
        )));
        Integer comId = comision.getId();

        LocalDate fechaPago = LocalDate.of(2026, 11, 20);
        ComisionPagarDTO pagarDto = new ComisionPagarDTO(fechaPago);

        mockMvc.perform(patch("/api/comisiones/" + comId + "/pagar")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pagarDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Pagada"))
                .andExpect(jsonPath("$.fechaPago").value("2026-11-20"));

        Comision actualizada = fromMaster(() -> comisionRepository.findById(comId).orElseThrow());
        assertEquals("Pagada", actualizada.getEstado());
        assertEquals(fechaPago, actualizada.getFechaPago());
    }

    @Test
    @DisplayName("22. Pagos y cancelaciones - Se registra correctamente fechaPago automática si no se proporciona")
    void test22_fechaPagoAutomaticaSiNoSeEnvia() throws Exception {
        Operacion op = fromMaster(() -> operacionRepository.save(new Operacion(
                clienteRepository.findById(1).orElseThrow(),
                propiedadRepository.findById(2).orElseThrow(),
                agente2, "Venta", new BigDecimal("50000.00"), "USD",
                LocalDate.now(), "Concretada", "Test pago 22"
        )));
        Comision comision = fromMaster(() -> comisionRepository.save(new Comision(
                "Venta", op, null, agente2, new BigDecimal("50000.00"),
                new BigDecimal("3.00"), new BigDecimal("1500.00"), "USD",
                "Pendiente", LocalDate.now()
        )));
        Integer comId = comision.getId();

        mockMvc.perform(patch("/api/comisiones/" + comId + "/pagar")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Pagada"))
                .andExpect(jsonPath("$.fechaPago").value(LocalDate.now().toString()));
    }

    @Test
    @DisplayName("23. Pagos y cancelaciones - AGENTE no puede registrar pagos (HTTP 403)")
    void test23_agenteNoPuedeRegistrarPagos() throws Exception {
        mockMvc.perform(patch("/api/comisiones/2/pagar")
                        .header("Authorization", "Bearer " + tokenAgente4))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("24. Pagos y cancelaciones - Una comisión pagada no puede cancelarse ni eliminarse")
    void test24_comisionPagadaNoPuedeCancelarseNiEliminarse() throws Exception {
        // Comisión semilla #1 está 'Pagada'
        mockMvc.perform(patch("/api/comisiones/1/cancelar")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("No se puede cancelar una comisión que ya ha sido pagada")));

        mockMvc.perform(delete("/api/comisiones/1")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("No se puede eliminar una comisión en estado 'Pagada'")));
    }

    @Test
    @DisplayName("25. Pagos y cancelaciones - Una comisión cancelada no puede pagarse")
    void test25_comisionCanceladaNoPuedePagarse() throws Exception {
        // Crear comision cancelada de prueba
        Operacion op = fromMaster(() -> operacionRepository.save(new Operacion(
                clienteRepository.findById(1).orElseThrow(),
                propiedadRepository.findById(2).orElseThrow(),
                agente2, "Venta", new BigDecimal("80000.00"), "USD",
                LocalDate.now(), "Concretada", "Test comision cancelada 25"
        )));
        Comision c = fromMaster(() -> comisionRepository.save(new Comision(
                "Venta", op, null, agente2, new BigDecimal("80000.00"),
                new BigDecimal("3.00"), new BigDecimal("2400.00"), "USD",
                "Cancelada", LocalDate.now()
        )));

        mockMvc.perform(patch("/api/comisiones/" + c.getId() + "/pagar")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("No se puede pagar una comisión que se encuentra cancelada")));
    }

    @Test
    @DisplayName("26. Pagos y cancelaciones - Transiciones inválidas como pagar comisión ya pagada son rechazadas")
    void test26_transicionesInvalidasSonRechazadas() throws Exception {
        // Comisión #1 ya está pagada
        mockMvc.perform(patch("/api/comisiones/1/pagar")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ya se encuentra pagada")));
    }

    // =========================================================================
    // GRUPO 6: INTEGRIDAD Y CAMBIOS POSTERIORES
    // =========================================================================

    @Test
    @DisplayName("27. Integridad - Una venta cancelada cancela automáticamente una comisión pendiente")
    void test27_ventaCanceladaCancelaComisionPendiente() throws Exception {
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("250000.00"), "USD",
                LocalDate.now(), "En negociación", "Test cancelacion de venta"
        );
        String res = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer opId = objectMapper.readTree(res).get("id").asInt();

        // Pasar a Concretada
        mockMvc.perform(patch("/api/operaciones/" + opId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OperacionEstadoDTO("Concretada", "Concretada inicial"))))
                .andExpect(status().isOk());

        Comision comision = comisionRepository.findByOperacionId(opId).orElseThrow();
        assertEquals("Pendiente", comision.getEstado());

        // Cancelar operación
        mockMvc.perform(patch("/api/operaciones/" + opId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OperacionEstadoDTO("Cancelada", "Operación caída"))))
                .andExpect(status().isOk());

        Comision comisionDespues = comisionRepository.findByOperacionId(opId).orElseThrow();
        assertEquals("Cancelada", comisionDespues.getEstado());
    }

    @Test
    @DisplayName("28. Integridad - Una comisión pagada no se cancela automáticamente si la venta se cancela")
    void test28_comisionPagadaNoSeCancelaAutomaticamente() throws Exception {
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("180000.00"), "USD",
                LocalDate.now(), "Concretada", "Test pagada no se cancela"
        );
        String res = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer opId = objectMapper.readTree(res).get("id").asInt();
        Comision comision = comisionRepository.findByOperacionId(opId).orElseThrow();

        // Marcar como pagada
        comision.setEstado("Pagada");
        comision.setFechaPago(LocalDate.now());
        comisionRepository.save(comision);

        // Cancelar la operación
        mockMvc.perform(patch("/api/operaciones/" + opId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OperacionEstadoDTO("Cancelada", "Venta resuelta judicialmente"))))
                .andExpect(status().isOk());

        Comision comisionDespues = comisionRepository.findByOperacionId(opId).orElseThrow();
        assertEquals("Pagada", comisionDespues.getEstado(), "La comisión pagada debe conservarse y no cancelarse automáticamente");
    }

    @Test
    @DisplayName("29. Integridad - Finalizar un alquiler no cancela su comisión")
    void test29_finalizarAlquilerNoCancelaComision() throws Exception {
        AlquilerCreateDTO createDto = new AlquilerCreateDTO(
                1, 1, LocalDate.now(), LocalDate.now().plusYears(1),
                new BigDecimal("1500.00"), "USD", "Activo", "Test finalizacion no cancela comision"
        );

        String res = mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer alqId = objectMapper.readTree(res).get("id").asInt();
        Comision comision = comisionRepository.findByAlquilerId(alqId).orElseThrow();
        assertEquals("Pendiente", comision.getEstado());

        // Finalizar el contrato de alquiler
        mockMvc.perform(patch("/api/alquileres/" + alqId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new com.inmobiliaria.backend.dto.AlquilerEstadoDTO("Finalizado", "Término contractual"))))
                .andExpect(status().isOk());

        Comision comisionDespues = comisionRepository.findByAlquilerId(alqId).orElseThrow();
        assertEquals("Pendiente", comisionDespues.getEstado(), "Finalizar un alquiler no debe cancelar su comisión devengada");
    }

    @Test
    @DisplayName("30. Integridad - No se generan duplicados después de reactivar un origen")
    void test30_noGeneraDuplicadoTrasReactivarOrigen() throws Exception {
        AlquilerCreateDTO createDto = new AlquilerCreateDTO(
                1, 1, LocalDate.now(), LocalDate.now().plusYears(1),
                new BigDecimal("1800.00"), "USD", "Activo", "Test reactivacion"
        );

        String res = mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer alqId = objectMapper.readTree(res).get("id").asInt();

        // Finalizar
        mockMvc.perform(patch("/api/alquileres/" + alqId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new com.inmobiliaria.backend.dto.AlquilerEstadoDTO("Finalizado", "Pausa"))))
                .andExpect(status().isOk());

        // Reactivar a Activo
        mockMvc.perform(patch("/api/alquileres/" + alqId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new com.inmobiliaria.backend.dto.AlquilerEstadoDTO("Activo", "Reactivado"))))
                .andExpect(status().isOk());

        long count = comisionRepository.findAll().stream()
                .filter(c -> c.getAlquiler() != null && c.getAlquiler().getId().equals(alqId))
                .count();
        assertEquals(1, count, "Reactivar un contrato no debe generar una segunda comisión");
    }
}
