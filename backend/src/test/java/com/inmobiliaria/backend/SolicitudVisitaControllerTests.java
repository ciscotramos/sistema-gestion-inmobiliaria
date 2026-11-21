package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.SolicitudVisitaEstadoDTO;
import com.inmobiliaria.backend.dto.SolicitudVisitaPublicDTO;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.ClienteRepository;
import com.inmobiliaria.backend.repository.SolicitudVisitaRepository;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class SolicitudVisitaControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SolicitudVisitaRepository solicitudVisitaRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String tokenAdmin;
    private String tokenAgente;
    private Usuario admin;
    private Usuario agente;

    @BeforeEach
    void setUp() {
        admin = usuarioRepository.findByEmail("admin@inmobiliaria.com").orElseThrow();
        agente = usuarioRepository.findByEmail("juan.perez@inmobiliaria.com").orElseThrow();

        tokenAdmin = jwtService.generateToken(admin);
        tokenAgente = jwtService.generateToken(agente);
    }

    @AfterEach
    void tearDown() {
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        txTemplate.execute(status -> {
            // Eliminar solicitudes de visita creadas en tests (id > 6)
            solicitudVisitaRepository.findAll().stream()
                    .filter(v -> v.getId() != null && v.getId() > 6)
                    .forEach(v -> {
                        try {
                            solicitudVisitaRepository.delete(v);
                        } catch (Exception ignored) {}
                    });

            // Eliminar clientes creados en tests (id > 8)
            clienteRepository.findAll().stream()
                    .filter(cl -> cl.getId() != null && cl.getId() > 8)
                    .forEach(cl -> {
                        try {
                            clienteRepository.delete(cl);
                        } catch (Exception ignored) {}
                    });
            return null;
        });
    }

    @Test
    @DisplayName("VISITAS 1: Registro público de solicitud de visita crea cliente y hereda asesor")
    void test1_crearSolicitudVisitaPublicaValida() throws Exception {
        SolicitudVisitaPublicDTO dto = new SolicitudVisitaPublicDTO(
                "Martina",
                "VisitaTest",
                "martina.visita@example.com",
                "+51 911223344",
                2, // Propiedad 2 asignada al agente 2 (Juan Pérez)
                LocalDate.now().plusDays(2),
                "Tarde (14:00 - 18:00)",
                "Deseo acudir con mi esposo a revisar los acabados."
        );

        mockMvc.perform(post("/api/public/visitas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(6)))
                .andExpect(jsonPath("$.propiedadId", is(2)))
                .andExpect(jsonPath("$.agenteId", is(2)))
                .andExpect(jsonPath("$.estado", is("Pendiente")))
                .andExpect(jsonPath("$.clienteEmail", is("martina.visita@example.com")));
    }

    @Test
    @DisplayName("VISITAS 2: Solicitud con propiedad inexistente devuelve 404 Not Found")
    void test2_crearSolicitudVisitaPropiedadInexistenteDevuelve404() throws Exception {
        SolicitudVisitaPublicDTO dto = new SolicitudVisitaPublicDTO(
                "Inexistente",
                "User",
                "inexistente@example.com",
                "+51 911223344",
                99999,
                LocalDate.now().plusDays(2),
                "Mañana",
                "Consulta"
        );

        mockMvc.perform(post("/api/public/visitas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("VISITAS 3: Solicitud con fecha pasada devuelve 400 Bad Request")
    void test3_crearSolicitudVisitaFechaPasadaDevuelve400() throws Exception {
        SolicitudVisitaPublicDTO dto = new SolicitudVisitaPublicDTO(
                "Fecha",
                "Pasada",
                "pasada@example.com",
                "+51 911223344",
                2,
                LocalDate.now().minusDays(2),
                "Mañana",
                "Fecha inválida"
        );

        mockMvc.perform(post("/api/public/visitas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("VISITAS 4: Listar visitas como ADMIN devuelve 200 OK con semillas existentes")
    void test4_listarVisitasComoAdmin() throws Exception {
        mockMvc.perform(get("/api/visitas")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(6))))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(6)));
    }

    @Test
    @DisplayName("VISITAS 5: Listar visitas como AGENTE devuelve 200 OK con filtro por asignación")
    void test5_listarVisitasComoAgente() throws Exception {
        mockMvc.perform(get("/api/visitas")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", not(empty())));
    }

    @Test
    @DisplayName("VISITAS 6: AGENTE recibe 403 al intentar consultar visita de otro asesor (Anti-IDOR)")
    void test6_obtenerDetalleVisitaAntiIdor() throws Exception {
        // Visita 2 está asignada al agente 4 (Carlos Rodríguez). Juan Pérez (agente 2) no debe acceder.
        mockMvc.perform(get("/api/visitas/2")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("VISITAS 7: AGENTE puede consultar detalle de visita propia")
    void test7_obtenerDetalleVisitaPropia() throws Exception {
        // Visita 1 está asignada al agente 2 (Juan Pérez)
        mockMvc.perform(get("/api/visitas/1")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.agenteId", is(2)))
                .andExpect(jsonPath("$.propiedadId", is(2)));
    }

    @Test
    @DisplayName("VISITAS 8: Actualizar estado de visita a Confirmada")
    void test8_actualizarEstadoVisita() throws Exception {
        SolicitudVisitaEstadoDTO dto = new SolicitudVisitaEstadoDTO("Confirmada");

        mockMvc.perform(patch("/api/visitas/1/estado")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("Confirmada")));
    }

    @Test
    @DisplayName("VISITAS 9: Actualizar estado de visita con valor inválido devuelve 400 Bad Request")
    void test9_actualizarEstadoVisitaInvalidoDevuelve400() throws Exception {
        SolicitudVisitaEstadoDTO dto = new SolicitudVisitaEstadoDTO("InexistenteEstado");

        mockMvc.perform(patch("/api/visitas/1/estado")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }
}
