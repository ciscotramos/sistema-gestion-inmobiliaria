package com.inmobiliaria.backend;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El catálogo público no debe hacer una consulta por propiedad (problema N+1):
 * con default_batch_fetch_size, imágenes y características se cargan en lote.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
public class CatalogoConsultasTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("GET /api/propiedades (12 por página) usa un número acotado de consultas SQL")
    void catalogoSinConsultasNMasUno() throws Exception {
        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        mockMvc.perform(get("/api/propiedades").param("page", "0").param("size", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(12));

        long consultas = stats.getPrepareStatementCount();
        // Página + conteo + lote de imágenes + lote de características (+ margen): sin N+1 serían 26 o más
        assertTrue(consultas <= 8, "El catálogo ejecutó " + consultas + " consultas SQL (se esperaban 8 o menos)");
    }
}
