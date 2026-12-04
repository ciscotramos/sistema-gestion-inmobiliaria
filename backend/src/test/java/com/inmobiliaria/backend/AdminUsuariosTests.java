package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.AgenteEstadoDTO;
import com.inmobiliaria.backend.dto.AgenteUpdateDTO;
import com.inmobiliaria.backend.dto.LoginRequestDTO;
import com.inmobiliaria.backend.model.Usuario;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Gestión de usuarios desde el panel de administración: edición, activación y
 * desactivación lógica. Cada prueba trabaja sobre un agente propio que se elimina al final.
 */
@SpringBootTest
@AutoConfigureMockMvc
public class AdminUsuariosTests {

    private static final String EMAIL_PRUEBA = "agente.prueba.admin@inmobiliaria.com";
    private static final String CLAVE_PRUEBA = "clave-prueba-123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private PlatformTransactionManager transactionManager;

    private String tokenAdmin;
    private String tokenAgente;
    private Usuario admin;
    private Integer idPrueba;

    @BeforeEach
    void setUp() {
        admin = usuarioRepository.findByEmail("admin@inmobiliaria.com").orElseThrow();
        Usuario agente = usuarioRepository.findByEmail("juan.perez@inmobiliaria.com").orElseThrow();
        tokenAdmin = jwtService.generateToken(admin);
        tokenAgente = jwtService.generateToken(agente);

        idPrueba = new TransactionTemplate(transactionManager).execute(status -> {
            usuarioRepository.findByEmail(EMAIL_PRUEBA).ifPresent(usuarioRepository::delete);
            usuarioRepository.flush();
            Usuario u = new Usuario("Agente de Prueba", EMAIL_PRUEBA, passwordEncoder.encode(CLAVE_PRUEBA),
                    "AGENTE", "999888777", "Asesor Inmobiliario");
            return usuarioRepository.save(u).getId();
        });
    }

    @AfterEach
    void limpiar() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                usuarioRepository.findById(idPrueba).ifPresent(usuarioRepository::delete));
    }

    @Test
    @DisplayName("ADMIN actualiza nombre, teléfono y cargo de un agente (200)")
    void actualizaDatos() throws Exception {
        AgenteUpdateDTO dto = new AgenteUpdateDTO("Agente Editado", EMAIL_PRUEBA, "+51 911 222 333", "Asesor Senior", null);
        mockMvc.perform(put("/api/admin/agentes/" + idPrueba)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Agente Editado"))
                .andExpect(jsonPath("$.telefono").value("+51 911 222 333"))
                .andExpect(jsonPath("$.cargo").value("Asesor Senior"))
                .andExpect(jsonPath("$.rol").value("AGENTE"));
    }

    @Test
    @DisplayName("No se puede usar el correo de otro usuario (409)")
    void correoDuplicado() throws Exception {
        AgenteUpdateDTO dto = new AgenteUpdateDTO("Agente de Prueba", "admin@inmobiliaria.com", null, null, null);
        mockMvc.perform(put("/api/admin/agentes/" + idPrueba)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Un agente desactivado no puede iniciar sesión y al reactivarlo sí")
    void desactivarYReactivar() throws Exception {
        String login = objectMapper.writeValueAsString(new LoginRequestDTO(EMAIL_PRUEBA, CLAVE_PRUEBA));

        mockMvc.perform(patch("/api/admin/agentes/" + idPrueba + "/estado")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgenteEstadoDTO("Inactivo"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Inactivo"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/admin/agentes/" + idPrueba + "/estado")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgenteEstadoDTO("Activo"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Activo"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("El administrador no puede desactivar su propia cuenta (400)")
    void noDesactivaSuPropiaCuenta() throws Exception {
        mockMvc.perform(patch("/api/admin/agentes/" + admin.getId() + "/estado")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgenteEstadoDTO("Inactivo"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Estado inválido se rechaza con 400")
    void estadoInvalido() throws Exception {
        mockMvc.perform(patch("/api/admin/agentes/" + idPrueba + "/estado")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgenteEstadoDTO("Borrado"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Un AGENTE no puede editar usuarios (403)")
    void agenteNoPuedeEditar() throws Exception {
        AgenteUpdateDTO dto = new AgenteUpdateDTO("Intento", EMAIL_PRUEBA, null, null, null);
        mockMvc.perform(put("/api/admin/agentes/" + idPrueba)
                        .header("Authorization", "Bearer " + tokenAgente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Usuario inexistente responde 404")
    void usuarioInexistente() throws Exception {
        AgenteUpdateDTO dto = new AgenteUpdateDTO("Nadie", "nadie@inmobiliaria.com", null, null, null);
        mockMvc.perform(put("/api/admin/agentes/999999")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }
}
