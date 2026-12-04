package com.inmobiliaria.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.backend.dto.PropiedadUpdateDTO;
import com.inmobiliaria.backend.model.Propiedad;
import com.inmobiliaria.backend.model.Usuario;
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
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Bloqueo optimista (@Version) sobre propiedades: dos usuarios editan la misma
 * propiedad y el segundo en guardar recibe HTTP 409 en lugar de sobrescribir
 * los cambios del primero (actualización perdida).
 */
@SpringBootTest
@AutoConfigureMockMvc
public class ConcurrenciaOptimistaTests {

    /** Propiedad de los datos iniciales usada solo para estas pruebas. */
    private static final int PROPIEDAD_ID = 12;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PropiedadRepository propiedadRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String tokenAdmin;
    private String descripcionOriginal;

    @BeforeEach
    void setUp() {
        Usuario admin = usuarioRepository.findByEmail("admin@inmobiliaria.com").orElseThrow();
        tokenAdmin = jwtService.generateToken(admin);
        descripcionOriginal = enEscritura(() -> propiedadRepository.findById(PROPIEDAD_ID).orElseThrow().getDescripcion());
    }

    @AfterEach
    void restaurar() {
        enEscritura(() -> {
            Propiedad p = propiedadRepository.findById(PROPIEDAD_ID).orElseThrow();
            p.setDescripcion(descripcionOriginal);
            return propiedadRepository.save(p);
        });
    }

    @Test
    @DisplayName("La versión se incrementa en cada actualización de la propiedad")
    void versionSeIncrementa() {
        Integer antes = enEscritura(() -> propiedadRepository.findById(PROPIEDAD_ID).orElseThrow().getVersion());
        assertNotNull(antes);

        enEscritura(() -> {
            Propiedad p = propiedadRepository.findById(PROPIEDAD_ID).orElseThrow();
            p.setDescripcion("Cambio de prueba de versión");
            return propiedadRepository.save(p);
        });

        Integer despues = enEscritura(() -> propiedadRepository.findById(PROPIEDAD_ID).orElseThrow().getVersion());
        assertEquals(antes + 1, despues);
    }

    @Test
    @DisplayName("Guardar una copia desactualizada lanza OptimisticLockingFailureException")
    void copiaDesactualizadaEsRechazada() {
        // Usuario A abre la propiedad
        Propiedad copiaA = enEscritura(() -> propiedadRepository.findById(PROPIEDAD_ID).orElseThrow());

        // Usuario B guarda primero
        enEscritura(() -> {
            Propiedad copiaB = propiedadRepository.findById(PROPIEDAD_ID).orElseThrow();
            copiaB.setDescripcion("Guardado por el usuario B");
            return propiedadRepository.save(copiaB);
        });

        // Usuario A intenta guardar sobre una versión vieja
        copiaA.setDescripcion("Guardado por el usuario A");
        assertThrows(ObjectOptimisticLockingFailureException.class,
                () -> enEscritura(() -> propiedadRepository.save(copiaA)));
    }

    @Test
    @DisplayName("PUT /api/propiedades/{id} con versión desactualizada responde 409 Conflict")
    void putConVersionDesactualizadaResponde409() throws Exception {
        Propiedad actual = enEscritura(() -> propiedadRepository.findById(PROPIEDAD_ID).orElseThrow());
        Integer versionLeida = actual.getVersion();

        // Primer guardado con la versión correcta: 200 y la versión avanza
        PropiedadUpdateDTO primero = dtoDesde(actual, "Edición del primer usuario", versionLeida);
        mockMvc.perform(put("/api/propiedades/" + PROPIEDAD_ID)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(primero)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(versionLeida + 1));

        // Segundo guardado con la versión que ya quedó vieja: 409
        PropiedadUpdateDTO segundo = dtoDesde(actual, "Edición del segundo usuario", versionLeida);
        mockMvc.perform(put("/api/propiedades/" + PROPIEDAD_ID)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(segundo)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    private PropiedadUpdateDTO dtoDesde(Propiedad p, String descripcion, Integer version) {
        PropiedadUpdateDTO dto = new PropiedadUpdateDTO();
        dto.setTitulo(p.getTitulo());
        dto.setDescripcion(descripcion);
        dto.setOperacion(p.getOperacion());
        dto.setTipo(p.getTipo());
        dto.setPrecio(p.getPrecio());
        dto.setMoneda(p.getMoneda());
        dto.setDistritoId(p.getDistrito().getId());
        dto.setCaracteristicasIds(null);
        dto.setVersion(version);
        return dto;
    }

    /** Ejecuta en una transacción de escritura (nodo Master). */
    private <T> T enEscritura(java.util.function.Supplier<T> accion) {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        return tx.execute(status -> {
            T r = accion.get();
            if (r instanceof Propiedad p && p.getDistrito() != null) {
                p.getDistrito().getId(); // inicializa la referencia para usarla fuera de la transacción
            }
            return r;
        });
    }
}
