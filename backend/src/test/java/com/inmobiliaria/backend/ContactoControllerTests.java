package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.ContactoAsignarDTO;
import com.inmobiliaria.backend.dto.ContactoEstadoDTO;
import com.inmobiliaria.backend.dto.ContactoPublicCreateDTO;
import com.inmobiliaria.backend.dto.SeguimientoCreateDTO;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.ClienteRepository;
import com.inmobiliaria.backend.repository.ContactoRepository;
import com.inmobiliaria.backend.repository.SeguimientoContactoRepository;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class ContactoControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ContactoRepository contactoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private SeguimientoContactoRepository seguimientoContactoRepository;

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
            // Eliminar seguimientos de prueba
            seguimientoContactoRepository.findAll().stream()
                    .filter(s -> s.getId() != null && s.getId() > 6)
                    .forEach(s -> {
                        try {
                            seguimientoContactoRepository.delete(s);
                        } catch (Exception ignored) {}
                    });

            // Eliminar contactos de prueba
            contactoRepository.findAll().stream()
                    .filter(c -> c.getId() != null && c.getId() > 8)
                    .forEach(c -> {
                        try {
                            contactoRepository.delete(c);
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
    @DisplayName("CONTACTO 1: Registro público general sin propiedad crea cliente y contacto sin agente")
    void test1_crearContactoPublicoGeneral() throws Exception {
        ContactoPublicCreateDTO dto = new ContactoPublicCreateDTO(
                "Carlos",
                "TestGeneral",
                "test.general@example.com",
                "+51 988776655",
                "Consulta general de servicios inmobiliarios",
                null
        );

        mockMvc.perform(post("/api/public/contactos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(8)))
                .andExpect(jsonPath("$.tipo", is("Contacto general")))
                .andExpect(jsonPath("$.estado", is("Pendiente")))
                .andExpect(jsonPath("$.clienteEmail", is("test.general@example.com")))
                .andExpect(jsonPath("$.propiedadId").doesNotExist())
                .andExpect(jsonPath("$.agenteId").doesNotExist());
    }

    @Test
    @DisplayName("CONTACTO 2: Registro público desde propiedad hereda el asesor asignado a la propiedad")
    void test2_crearContactoPublicoDesdePropiedad() throws Exception {
        ContactoPublicCreateDTO dto = new ContactoPublicCreateDTO(
                "Laura",
                "TestPropiedad",
                "test.propiedad@example.com",
                "+51 999112233",
                "Me interesa agendar una llamada sobre este departamento",
                2 // Propiedad 2 asignada al agente 2 (Juan Pérez)
        );

        mockMvc.perform(post("/api/public/contactos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(8)))
                .andExpect(jsonPath("$.tipo", is("Contacto desde propiedad")))
                .andExpect(jsonPath("$.propiedadId", is(2)))
                .andExpect(jsonPath("$.agenteId", is(2)))
                .andExpect(jsonPath("$.agenteNombre", containsString("Juan")));
    }

    @Test
    @DisplayName("CONTACTO 3: Registro público reutiliza cliente existente sin duplicarlo")
    void test3_crearContactoReutilizaClienteExistente() throws Exception {
        // Cliente semilla 1: amorales@empresa.pe (Alejandro Morales Benavides)
        ContactoPublicCreateDTO dto = new ContactoPublicCreateDTO(
                "Alejandro",
                "Morales",
                "amorales@empresa.pe",
                "+51 981 112 233",
                "Nueva consulta sobre alquiler de oficinas",
                null
        );

        mockMvc.perform(post("/api/public/contactos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId", is(1)))
                .andExpect(jsonPath("$.clienteEmail", is("amorales@empresa.pe")));
    }

    @Test
    @DisplayName("CONTACTO 4: Listar contactos como ADMIN devuelve 200 OK con semillas existentes")
    void test4_listarContactosComoAdmin() throws Exception {
        mockMvc.perform(get("/api/contactos")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(8))))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(8)));
    }

    @Test
    @DisplayName("CONTACTO 5: Listar contactos como AGENTE filtra solo propios o no asignados")
    void test5_listarContactosComoAgente() throws Exception {
        mockMvc.perform(get("/api/contactos")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", not(empty())));
    }

    @Test
    @DisplayName("CONTACTO 6: AGENTE recibe 403 al intentar ver contacto asignado a otro asesor (Anti-IDOR)")
    void test6_obtenerDetalleContactoAntiIdor() throws Exception {
        // Contacto 2 está asignado al agente 4 (Carlos Rodríguez). Juan Pérez (agente 2) no debe verlo.
        mockMvc.perform(get("/api/contactos/2")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CONTACTO 7: AGENTE puede ver contacto asignado a sí mismo junto con sus seguimientos")
    void test7_obtenerDetalleContactoPropio() throws Exception {
        // Contacto 1 está asignado a Juan Pérez (agente 2)
        mockMvc.perform(get("/api/contactos/1")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.agenteId", is(2)))
                .andExpect(jsonPath("$.seguimientos", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    @DisplayName("CONTACTO 8: Actualizar estado de contacto")
    void test8_actualizarEstadoContacto() throws Exception {
        ContactoEstadoDTO dto = new ContactoEstadoDTO("Atendido");

        mockMvc.perform(patch("/api/contactos/1/estado")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("Atendido")));
    }

    @Test
    @DisplayName("CONTACTO 9: Reasignar contacto a agente como ADMIN")
    void test9_asignarAgenteComoAdmin() throws Exception {
        ContactoAsignarDTO dto = new ContactoAsignarDTO(2);

        mockMvc.perform(put("/api/contactos/6/asignar")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agenteId", is(2)));
    }

    @Test
    @DisplayName("CONTACTO 10: AGENTE no puede reasignar contactos (devuelve 403 Forbidden)")
    void test10_asignarAgenteComoAgenteDevuelve403() throws Exception {
        ContactoAsignarDTO dto = new ContactoAsignarDTO(2);

        mockMvc.perform(put("/api/contactos/6/asignar")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CONTACTO 11: Registrar nueva nota de seguimiento a un contacto")
    void test11_agregarSeguimiento() throws Exception {
        SeguimientoCreateDTO dto = new SeguimientoCreateDTO("Se envió cotización formal al cliente por correo electrónico.");

        mockMvc.perform(post("/api/contactos/1/seguimientos")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(6)))
                .andExpect(jsonPath("$.contactoId", is(1)))
                .andExpect(jsonPath("$.agenteId", is(2)))
                .andExpect(jsonPath("$.nota", containsString("cotización formal")));
    }
}
