package com.inmobiliaria.backend;

import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.repository.PropiedadRepository;
import com.inmobiliaria.backend.repository.UsuarioRepository;
import com.inmobiliaria.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class ReporteControllerTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PropiedadRepository propiedadRepository;
    @Autowired private JwtService jwtService;

    private String tokenAdmin;
    private String tokenAgente;

    @BeforeEach
    void setUp() {
        Usuario admin = usuarioRepository.findByEmail("admin@inmobiliaria.com").orElseThrow();
        Usuario agente = usuarioRepository.findByEmail("juan.perez@inmobiliaria.com").orElseThrow();
        tokenAdmin = jwtService.generateToken(admin);
        tokenAgente = jwtService.generateToken(agente);
    }

    @Test
    @DisplayName("GET /api/reportes/resumen devuelve datos reales de todas las secciones (ADMIN)")
    void resumenConDatosReales() throws Exception {
        long propiedades = propiedadRepository.count();
        mockMvc.perform(get("/api/reportes/resumen").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.propiedades.total").value((int) propiedades))
                .andExpect(jsonPath("$.propiedades.porEstado.Disponible").value(greaterThan(0)))
                .andExpect(jsonPath("$.operaciones.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.alquileres.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.clientes.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.contactos.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.comisiones.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.filtros.tipoOperacion").doesNotExist());
    }

    @Test
    @DisplayName("Filtro tipoOperacion=Venta excluye alquileres y comisiones de alquiler")
    void filtroVenta() throws Exception {
        mockMvc.perform(get("/api/reportes/resumen").param("tipoOperacion", "venta")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filtros.tipoOperacion").value("Venta"))
                .andExpect(jsonPath("$.alquileres.total").value(0))
                .andExpect(jsonPath("$.comisiones.desglose.Alquiler").doesNotExist())
                .andExpect(jsonPath("$.propiedades.desglose.Alquiler").doesNotExist());
    }

    @Test
    @DisplayName("Un rango de fechas sin datos devuelve totales en cero")
    void rangoSinDatos() throws Exception {
        mockMvc.perform(get("/api/reportes/resumen")
                        .param("desde", "2000-01-01").param("hasta", "2000-12-31")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operaciones.total").value(0))
                .andExpect(jsonPath("$.alquileres.total").value(0))
                .andExpect(jsonPath("$.comisiones.total").value(0));
    }

    @Test
    @DisplayName("Fecha 'desde' posterior a 'hasta' y tipo inválido responden 400")
    void filtrosInvalidos() throws Exception {
        mockMvc.perform(get("/api/reportes/resumen")
                        .param("desde", "2026-12-31").param("hasta", "2026-01-01")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reportes/resumen").param("tipoOperacion", "Permuta")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reportes/resumen").param("desde", "31/12/2026")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Exportar devuelve un CSV descargable con las secciones pedidas")
    void exportarCsv() throws Exception {
        mockMvc.perform(get("/api/reportes/exportar").param("seccion", "comisiones")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", startsWith("text/csv")))
                .andExpect(header().string("Content-Disposition", containsString("reporte_comisiones_")))
                .andExpect(content().string(containsString("Sección;Dimensión;Categoría;Valor")))
                .andExpect(content().string(containsString("comisiones;Total;Total;")));

        mockMvc.perform(get("/api/reportes/exportar").param("seccion", "inexistente")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Reportes: AGENTE recibe 403 y sin token 401")
    void control_de_acceso() throws Exception {
        mockMvc.perform(get("/api/reportes/resumen").header("Authorization", "Bearer " + tokenAgente))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reportes/resumen"))
                .andExpect(status().isUnauthorized());
    }
}
