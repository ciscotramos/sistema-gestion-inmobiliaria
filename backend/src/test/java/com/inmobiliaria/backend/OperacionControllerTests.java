package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.OperacionCreateDTO;
import com.inmobiliaria.backend.dto.OperacionEstadoDTO;
import com.inmobiliaria.backend.dto.OperacionUpdateDTO;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.OperacionRepository;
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
public class OperacionControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OperacionRepository operacionRepository;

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

            // Eliminar operaciones creadas en pruebas (id > 3)
            operacionRepository.findAll().stream()
                    .filter(o -> o.getId() != null && o.getId() > 3)
                    .forEach(o -> {
                        try {
                            operacionRepository.delete(o);
                        } catch (Exception ignored) {}
                    });

            // Restaurar estado de propiedad 2 a 'Disponible'
            propiedadRepository.findById(2).ifPresent(p -> {
                p.setEstado("Disponible");
                propiedadRepository.save(p);
            });

            return null;
        });
    }

    @Test
    @DisplayName("OPERACIONES 1: Listado completo para ADMIN y filtrado por estado")
    void test1_listarOperacionesComoAdmin() throws Exception {
        mockMvc.perform(get("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(3)));

        // Filtrar por estado 'Reservada'
        mockMvc.perform(get("/api/operaciones")
                        .param("estado", "Reservada")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].estado").value("Reservada"));
    }

    @Test
    @DisplayName("OPERACIONES 2: Listado para AGENTE aplica filtro Anti-IDOR")
    void test2_listarOperacionesComoAgenteAplicaFiltroAntiIDOR() throws Exception {
        mockMvc.perform(get("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].agenteId", everyItem(is(agente2.getId()))));
    }

    @Test
    @DisplayName("OPERACIONES 3: Detalle de operación y protección Anti-IDOR")
    void test3_detalleOperacionAntiIDOR() throws Exception {
        // Operación 2 está asignada al agente 4 (María Sánchez)
        // Agente 2 (Juan Pérez) intenta consultar -> 403 Forbidden
        mockMvc.perform(get("/api/operaciones/2")
                        .header("Authorization", "Bearer " + tokenAgente2))
                .andExpect(status().isForbidden());

        // Administrador consulta -> 200 OK
        mockMvc.perform(get("/api/operaciones/2")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.agenteId").value(agente4.getId()));
    }

    @Test
    @DisplayName("OPERACIONES 4: Creación de operación de venta exitosa hereda agente de propiedad")
    void test4_crearOperacionValidaHeredaAgente() throws Exception {
        // Propiedad 2 está asignada a Juan Pérez (agente 2) y en estado Venta/Disponible
        OperacionCreateDTO dto = new OperacionCreateDTO(
                1, // Cliente 1
                2, // Propiedad 2
                null, // No envía agente, debe heredarlo
                "Venta",
                new BigDecimal("480000.00"),
                "USD",
                LocalDate.now(),
                "En negociación",
                "Oferta recibida para evaluación."
        );

        mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.agenteId").value(agente2.getId()))
                .andExpect(jsonPath("$.estado").value("En negociación"));
    }

    @Test
    @DisplayName("OPERACIONES 5: Rechazar operación en propiedad de Alquiler")
    void test5_rechazarOperacionEnPropiedadAlquiler() throws Exception {
        // Propiedad 1 está configurada como 'Alquiler'
        OperacionCreateDTO dto = new OperacionCreateDTO(
                1,
                1, // Propiedad 1 (Alquiler)
                agente2.getId(),
                "Venta",
                new BigDecimal("150000.00"),
                "USD",
                LocalDate.now(),
                "En negociación",
                "Intento inválido de registrar venta en propiedad de alquiler"
        );

        mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("OPERACIONES 6: Rechazar operación en propiedad ya Vendida o Inactiva")
    void test6_rechazarOperacionEnPropiedadVendida() throws Exception {
        // Propiedad 10 está en estado 'Vendido'
        OperacionCreateDTO dto = new OperacionCreateDTO(
                1,
                10, // Propiedad 10 (Vendido)
                null,
                "Venta",
                new BigDecimal("260000.00"),
                "USD",
                LocalDate.now(),
                "En negociación",
                "Intento de venta en propiedad ya vendida"
        );

        mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("OPERACIONES 7: Transición a 'Reservada' sincroniza estado de propiedad a 'Reservado'")
    void test7_transicionReservadaActualizaPropiedad() throws Exception {
        // Crear operación inicial en negociación para propiedad 2
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("475000.00"), "USD",
                LocalDate.now(), "En negociación", "Prueba de reserva"
        );

        String response = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer operacionId = objectMapper.readTree(response).get("id").asInt();

        // Cambiar estado a 'Reservada'
        OperacionEstadoDTO estadoDto = new OperacionEstadoDTO("Reservada", "Arras depositadas");
        mockMvc.perform(patch("/api/operaciones/" + operacionId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Reservada"));

        // Verificar que la propiedad 2 ahora está en 'Reservado'
        TransactionTemplate txTemplate7 = new TransactionTemplate(transactionManager);
        txTemplate7.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        Propiedad p7 = txTemplate7.execute(status -> propiedadRepository.findById(2).orElseThrow());
        org.junit.jupiter.api.Assertions.assertEquals("Reservado", p7.getEstado());
    }

    @Test
    @DisplayName("OPERACIONES 8: Transición a 'Concretada' sincroniza estado de propiedad a 'Vendido'")
    void test8_transicionConcretadaActualizaPropiedad() throws Exception {
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("470000.00"), "USD",
                LocalDate.now(), "En negociación", "Prueba de venta final"
        );

        String response = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer operacionId = objectMapper.readTree(response).get("id").asInt();

        // Cambiar estado a 'Concretada'
        OperacionEstadoDTO estadoDto = new OperacionEstadoDTO("Concretada", "Minuta y escritura firmadas");
        mockMvc.perform(patch("/api/operaciones/" + operacionId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Concretada"));

        // Verificar que la propiedad 2 ahora está en 'Vendido'
        TransactionTemplate txTemplate8 = new TransactionTemplate(transactionManager);
        txTemplate8.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        Propiedad p8 = txTemplate8.execute(status -> propiedadRepository.findById(2).orElseThrow());
        org.junit.jupiter.api.Assertions.assertEquals("Vendido", p8.getEstado());
    }

    @Test
    @DisplayName("OPERACIONES 9: Cancelación de reserva devuelve propiedad a 'Disponible'")
    void test9_cancelarReservaDevuelvePropiedadADisponible() throws Exception {
        OperacionCreateDTO createDto = new OperacionCreateDTO(
                1, 2, agente2.getId(), "Venta", new BigDecimal("470000.00"), "USD",
                LocalDate.now(), "Reservada", "Reserva temporal"
        );

        String response = mockMvc.perform(post("/api/operaciones")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Integer operacionId = objectMapper.readTree(response).get("id").asInt();

        // Cancelar operación
        OperacionEstadoDTO estadoDto = new OperacionEstadoDTO("Cancelada", "Cliente desistió de compra");
        mockMvc.perform(patch("/api/operaciones/" + operacionId + "/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cancelada"));

        // Verificar que la propiedad 2 volvió a 'Disponible'
        TransactionTemplate txTemplate9 = new TransactionTemplate(transactionManager);
        txTemplate9.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        Propiedad p9 = txTemplate9.execute(status -> propiedadRepository.findById(2).orElseThrow());
        org.junit.jupiter.api.Assertions.assertEquals("Disponible", p9.getEstado());
    }

    @Test
    @DisplayName("OPERACIONES 10: Anti-IDOR en modificación: Agente 2 no puede modificar operación de Agente 4")
    void test10_agenteNoPuedeModificarOperacionAjena() throws Exception {
        // Operación 2 pertenece a Agente 4
        OperacionEstadoDTO estadoDto = new OperacionEstadoDTO("Cancelada", "Intento de cancelación no autorizada");

        mockMvc.perform(patch("/api/operaciones/2/estado")
                        .header("Authorization", "Bearer " + tokenAgente2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estadoDto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("OPERACIONES 11: Impedir eliminación de operación que cuenta con comisión asociada")
    void test11_impedirEliminacionOperacionConComision() throws Exception {
        // Operación 1 tiene la comisión 1 vinculada en la base de datos
        mockMvc.perform(delete("/api/operaciones/1")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());
    }
}
