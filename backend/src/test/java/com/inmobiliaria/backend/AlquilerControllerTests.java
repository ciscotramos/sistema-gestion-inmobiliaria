package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.AlquilerCreateDTO;
import com.inmobiliaria.backend.dto.AlquilerEstadoDTO;
import com.inmobiliaria.backend.dto.AlquilerUpdateDTO;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.AlquilerRepository;
import com.inmobiliaria.backend.repository.PropiedadRepository;
import com.inmobiliaria.backend.repository.UsuarioRepository;
import com.inmobiliaria.backend.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class AlquilerControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AlquilerRepository alquilerRepository;

    @Autowired
    private com.inmobiliaria.backend.repository.ComisionRepository comisionRepository;

    @Autowired
    private PropiedadRepository propiedadRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String tokenAdmin;
    private String tokenAgente2;
    private String tokenAgente4;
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
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        txTemplate.execute(status -> {
            // Eliminar comisiones creadas en pruebas (id > 4)
            comisionRepository.findAll().stream()
                    .filter(c -> c.getId() != null && c.getId() > 4)
                    .forEach(c -> {
                        try {
                            comisionRepository.delete(c);
                        } catch (Exception ignored) {}
                    });

            // Eliminar alquileres creados en pruebas (id > 3)
            alquilerRepository.findAll().stream()
                    .filter(a -> a.getId() != null && a.getId() > 3)
                    .forEach(a -> {
                        try {
                            alquilerRepository.delete(a);
                        } catch (Exception ignored) {}
                    });

            // Restaurar estado de propiedad 1 a 'Disponible'
            propiedadRepository.findById(1).ifPresent(p -> {
                p.setEstado("Disponible");
                propiedadRepository.save(p);
            });

            return null;
        });
    }

    @Test
    @DisplayName("ALQUILERES 1: Listado completo para ADMIN y filtrado por estado")
    void test1_listarAlquileresComoAdmin() throws Exception {
        mockMvc.perform(get("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(3)));

        // Filtrar por estado 'Activo'
        mockMvc.perform(get("/api/alquileres")
                        .param("estado", "Activo")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].estado").value("Activo"));
    }

    @Test
    @DisplayName("ALQUILERES 2: Listado para AGENTE filtra propiedades asignadas (Anti-IDOR)")
    void test2_listarAlquileresComoAgenteAplicaFiltroAntiIDOR() throws Exception {
        mockMvc.perform(get("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAgente2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].agenteId", everyItem(is(agente2.getId()))));
    }

    @Test
    @DisplayName("ALQUILERES 3: Detalle de alquiler y protección Anti-IDOR")
    void test3_detalleAlquilerAntiIDOR() throws Exception {
        // Alquiler 2 corresponde a la propiedad 4 del agente 4 (María Sánchez)
        // Agente 2 (Juan Pérez) intenta consultar -> 403 Forbidden
        mockMvc.perform(get("/api/alquileres/2")
                        .header("Authorization", "Bearer " + tokenAgente2))
                .andExpect(status().isForbidden());

        // Administrador consulta -> 200 OK
        mockMvc.perform(get("/api/alquileres/2")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.agenteId").value(agente4.getId()));
    }

    @Test
    @DisplayName("ALQUILERES 4: Creación de contrato de alquiler actualiza propiedad a 'Alquilado'")
    void test4_crearAlquilerValidoSincronizaPropiedad() throws Exception {
        // Propiedad 1 está asignada a Juan Pérez (agente 2), operacion=Alquiler, estado=Disponible
        AlquilerCreateDTO dto = new AlquilerCreateDTO(
                1, // Cliente 1
                1, // Propiedad 1
                LocalDate.now().plusDays(1),
                LocalDate.now().plusYears(1),
                new BigDecimal("1500.00"),
                "USD",
                "Activo",
                "Contrato residencial por un año renovable."
        );

        mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.agenteId").value(agente2.getId()))
                .andExpect(jsonPath("$.estado").value("Activo"));

        // Verificar que la propiedad 1 ahora está como 'Alquilado'
        TransactionTemplate txTemplate4 = new TransactionTemplate(transactionManager);
        txTemplate4.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        Propiedad p4 = txTemplate4.execute(status -> propiedadRepository.findById(1).orElseThrow());
        org.junit.jupiter.api.Assertions.assertEquals("Alquilado", p4.getEstado());
    }

    @Test
    @DisplayName("ALQUILERES 5: Rechazar contrato de alquiler sobre propiedad de Venta")
    void test5_rechazarAlquilerEnPropiedadVenta() throws Exception {
        // Propiedad 2 está configurada como 'Venta'
        AlquilerCreateDTO dto = new AlquilerCreateDTO(
                1,
                2, // Propiedad 2 (Venta)
                LocalDate.now().plusDays(1),
                LocalDate.now().plusYears(1),
                new BigDecimal("2000.00"),
                "USD",
                "Activo",
                "Intento inválido de alquilar propiedad en venta"
        );

        mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("ALQUILERES 6: Rechazar contrato con fecha_fin <= fecha_inicio")
    void test6_rechazarFechasInvalidas() throws Exception {
        AlquilerCreateDTO dto = new AlquilerCreateDTO(
                1,
                1,
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(5), // Fecha fin menor a fecha inicio
                new BigDecimal("1500.00"),
                "USD",
                "Activo",
                "Contrato con fechas inconsistentes"
        );

        mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("ALQUILERES 7: Rechazar superposición de contratos de alquiler activos para una misma propiedad")
    void test7_rechazarSuperposicionContratosActivos() throws Exception {
        // Propiedad 9 tiene el Alquiler 1 activo del 2026-09-01 al 2029-08-31
        AlquilerCreateDTO dto = new AlquilerCreateDTO(
                2,
                9, // Propiedad 9
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2028, 1, 1),
                new BigDecimal("7500.00"),
                "PEN",
                "Activo", // Intento de contrato superpuesto
                "Superposición no permitida"
        );

        mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("ALQUILERES 8: Finalización de alquiler restaura estado de propiedad a 'Disponible'")
    void test8_finalizarAlquilerRestauraPropiedadADisponible() throws Exception {
        // Crear alquiler activo en propiedad 1
        AlquilerCreateDTO createDto = new AlquilerCreateDTO(
                1, 1, LocalDate.now().plusDays(1), LocalDate.now().plusMonths(6),
                new BigDecimal("1450.00"), "USD", "Activo", "Arrendamiento temporal"
        );

        String response = mockMvc.perform(post("/api/alquileres")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer alquilerId = objectMapper.readTree(response).get("id").asInt();

        // Cambiar estado a 'Finalizado'
        AlquilerEstadoDTO estadoDto = new AlquilerEstadoDTO("Finalizado", "Término anticipado de mutuo acuerdo");
        mockMvc.perform(patch("/api/alquileres/" + alquilerId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Finalizado"));

        // Verificar que la propiedad 1 volvió a 'Disponible'
        TransactionTemplate txTemplate8 = new TransactionTemplate(transactionManager);
        txTemplate8.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        Propiedad p8 = txTemplate8.execute(status -> propiedadRepository.findById(1).orElseThrow());
        org.junit.jupiter.api.Assertions.assertEquals("Disponible", p8.getEstado());
    }

    @Test
    @DisplayName("ALQUILERES 9: Anti-IDOR: Agente 2 no puede modificar alquiler de propiedad asignada a Agente 4")
    void test9_agenteNoPuedeModificarAlquilerAjeno() throws Exception {
        // Alquiler 2 corresponde a la propiedad 4 de la agente 4 (María Sánchez)
        AlquilerEstadoDTO estadoDto = new AlquilerEstadoDTO("Finalizado", "Intento de finalización no autorizada");

        mockMvc.perform(patch("/api/alquileres/2/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ALQUILERES 10: Impedir eliminación de contrato que cuenta con comisión asociada")
    void test10_impedirEliminacionAlquilerConComision() throws Exception {
        // Alquiler 1 tiene la comisión 3 vinculada
        mockMvc.perform(delete("/api/alquileres/1")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());
    }
}
