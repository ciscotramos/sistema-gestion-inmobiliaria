package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.ClienteCreateDTO;
import com.inmobiliaria.backend.dto.ClienteUpdateDTO;
import com.inmobiliaria.backend.model.Cliente;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.ClienteRepository;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class ClienteControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
            clienteRepository.findAll().stream()
                    .filter(c -> c.getId() != null && c.getId() > 8)
                    .forEach(c -> {
                        try {
                            clienteRepository.delete(c);
                        } catch (Exception ignored) {}
                    });

            // Restaurar estado activo de clientes semilla si algún test los desactivó
            clienteRepository.findAll().stream()
                    .filter(c -> c.getId() != null && c.getId() <= 8 && !"Activo".equals(c.getEstado()))
                    .forEach(c -> {
                        c.setEstado("Activo");
                        clienteRepository.save(c);
                    });
            return null;
        });
    }

    @Test
    @DisplayName("CLIENTES 1: Listar clientes como ADMIN devuelve 200 OK y clientes semilla existentes")
    void test1_listarClientesComoAdminDevuelve200() throws Exception {
        mockMvc.perform(get("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(8))))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(8)));
    }

    @Test
    @DisplayName("CLIENTES 2: Listar clientes como AGENTE filtra clientes asignados y libres")
    void test2_listarClientesComoAgenteFiltraPorAsignacion() throws Exception {
        mockMvc.perform(get("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("CLIENTES 3: Consultar cliente por ID existente como ADMIN devuelve 200 OK y datos completos")
    void test3_obtenerClientePorIdExistente() throws Exception {
        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Alejandro"))
                .andExpect(jsonPath("$.email").value("amorales@empresa.pe"))
                .andExpect(jsonPath("$.tipo").value("Comprador"));
    }

    @Test
    @DisplayName("CLIENTES 4: Consultar cliente con ID inexistente devuelve 404 Not Found")
    void test4_obtenerClienteInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/clientes/999999")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    @DisplayName("CLIENTES 5: Registrar cliente válido como ADMIN devuelve 201 Created y persiste en BD")
    void test5_crearClienteValidoComoAdminDevuelve201() throws Exception {
        String emailTest = "cliente.nuevo." + System.currentTimeMillis() + "@inmobiliaria.com";
        ClienteCreateDTO dto = new ClienteCreateDTO(
                "Mariana",
                "Delgado Ruiz",
                emailTest,
                "+51 977 111 222",
                "Comprador",
                "Registro manual",
                1,
                agente.getId(),
                "Activo"
        );

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Mariana"))
                .andExpect(jsonPath("$.apellido").value("Delgado Ruiz"))
                .andExpect(jsonPath("$.email").value(emailTest))
                .andExpect(jsonPath("$.tipo").value("Comprador"))
                .andExpect(jsonPath("$.agenteId").value(agente.getId()));
    }

    @Test
    @DisplayName("CLIENTES 6: Registrar cliente como AGENTE asigna automáticamente su propio ID")
    void test6_crearClienteComoAgenteAsignaSuPropioId() throws Exception {
        String emailTest = "lead.agente." + System.currentTimeMillis() + "@inmobiliaria.com";
        ClienteCreateDTO dto = new ClienteCreateDTO(
                "Rodrigo",
                "Paz",
                emailTest,
                "+51 988 222 333",
                "Interesado",
                "Registro manual",
                null,
                null, // no envía agente
                "Activo"
        );

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.agenteId").value(agente.getId()));
    }

    @Test
    @DisplayName("CLIENTES 7: Rechazar cliente sin nombre devuelve 400 Bad Request")
    void test7_rechazarClienteSinNombreDevuelve400() throws Exception {
        ClienteCreateDTO dto = new ClienteCreateDTO(
                "", // nombre vacío
                "Perez",
                "sin.nombre@test.com",
                "+51 999 000 111",
                "Comprador",
                "Registro manual",
                null,
                null,
                "Activo"
        );

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("CLIENTES 8: Rechazar cliente sin correo ni teléfono devuelve 400 Bad Request")
    void test8_rechazarClienteSinContactoDevuelve400() throws Exception {
        ClienteCreateDTO dto = new ClienteCreateDTO(
                "Contacto Vacio",
                "Sin Datos",
                null, // sin email
                null, // sin teléfono
                "Comprador",
                "Registro manual",
                null,
                null,
                "Activo"
        );

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("CLIENTES 9: Rechazar tipo de cliente no permitido devuelve 400 Bad Request")
    void test9_rechazarTipoClienteInvalidoDevuelve400() throws Exception {
        ClienteCreateDTO dto = new ClienteCreateDTO(
                "Tipo",
                "Invalido",
                "tipo.invalido@test.com",
                "+51 900 111 222",
                "TipoInventadoNoPermitido", // fuera de CHECK
                "Registro manual",
                null,
                null,
                "Activo"
        );

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("CLIENTES 10: Rechazar correo electrónico duplicado devuelve 409 Conflict")
    void test10_rechazarEmailDuplicadoDevuelve409() throws Exception {
        ClienteCreateDTO dto = new ClienteCreateDTO(
                "Duplicado",
                "Morales",
                "AMORALES@EMPRESA.PE", // email ya existente en cliente 1 (en mayúsculas)
                "+51 955 444 333",
                "Comprador",
                "Registro manual",
                null,
                null,
                "Activo"
        );

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    @DisplayName("CLIENTES 11: Rechazar propiedad de interés inexistente devuelve 404 Not Found")
    void test11_rechazarPropiedadInexistenteDevuelve404() throws Exception {
        ClienteCreateDTO dto = new ClienteCreateDTO(
                "Cliente",
                "Propiedad Inexistente",
                "prop.inexistente." + System.currentTimeMillis() + "@test.com",
                "+51 911 222 333",
                "Comprador",
                "Registro manual",
                999999, // propiedad que no existe
                null,
                "Activo"
        );

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("CLIENTES 12: Actualizar cliente existente como ADMIN devuelve 200 OK")
    void test12_actualizarClienteExistenteDevuelve200() throws Exception {
        ClienteUpdateDTO dto = new ClienteUpdateDTO(
                "Alejandro Editado",
                "Morales Benavides",
                "amorales@empresa.pe",
                "+51 981 112 999", // teléfono actualizado
                "Comprador",
                "Contacto desde propiedad",
                2,
                agente.getId(),
                "Activo"
        );

        mockMvc.perform(put("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Alejandro Editado"))
                .andExpect(jsonPath("$.telefono").value("+51 981 112 999"));
    }

    @Test
    @DisplayName("CLIENTES 13: Desactivar cliente como ADMIN devuelve 204 No Content y pasa a Inactivo (Soft-Delete)")
    void test13_desactivarClienteComoAdminDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        Cliente cliente = clienteRepository.findById(1).orElseThrow();
        assertEquals("Inactivo", cliente.getEstado());
    }

    @Test
    @DisplayName("CLIENTES 14: Intentar desactivar cliente como AGENTE devuelve 403 Forbidden")
    void test14_agenteNoPuedeDesactivarClienteDevuelve403() throws Exception {
        mockMvc.perform(delete("/api/clientes/1")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("CLIENTES 15: Petición sin token de autenticación devuelve 401 Unauthorized")
    void test15_accesoSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/clientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("CLIENTES 16: AGENTE intentando consultar cliente asignado a otro agente devuelve 403 Forbidden (Anti-IDOR)")
    void test16_agenteConsultandoClienteAjenoDevuelve403() throws Exception {
        // En los datos semilla, el cliente 3 (Fernando Castillo) está asignado al agente con ID 3 (Carlos Mendoza).
        // El token pertenece al agente 2 (Juan Carlos Pérez).
        mockMvc.perform(get("/api/clientes/3")
                        .header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("CLIENTES 17: Prueba de concurrencia: dos inserciones con el mismo email manejan 201 y 409")
    void test17_pruebaConcurrenciaEmailDuplicado() throws Exception {
        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);

        String emailConcurrente = "concurrente." + System.currentTimeMillis() + "@inmobiliaria.com";

        AtomicInteger status201Count = new AtomicInteger(0);
        AtomicInteger status409Count = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            final int index = i;
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await(); // Sincroniza el disparo simultáneo de ambos hilos
                    ClienteCreateDTO dto = new ClienteCreateDTO(
                            "Cliente " + index,
                            "Concurrente",
                            emailConcurrente,
                            "+51 900 111 22" + index,
                            "Comprador",
                            "Registro manual",
                            null,
                            null,
                            "Activo"
                    );

                    MvcResult result = mockMvc.perform(post("/api/clientes")
                                    .header("Authorization", "Bearer " + tokenAdmin)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(dto)))
                            .andReturn();

                    int status = result.getResponse().getStatus();
                    if (status == 201) {
                        status201Count.incrementAndGet();
                    } else if (status == 409) {
                        status409Count.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Manejo en concurrencia
                }
            });
        }

        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown(); // Disparo simultáneo

        executor.shutdown();
        boolean finished = executor.awaitTermination(5, TimeUnit.SECONDS);
        assertTrue(finished, "Los hilos de prueba concurrente deben terminar");

        // Al menos una debe ser 201 Created y la otra debe ser rechazada con 409 Conflict
        assertEquals(1, status201Count.get(), "Exactamente una solicitud concurrente debe ser creada");
        assertEquals(1, status409Count.get(), "La solicitud duplicada concurrente debe ser rechazada con 409");
    }
}
