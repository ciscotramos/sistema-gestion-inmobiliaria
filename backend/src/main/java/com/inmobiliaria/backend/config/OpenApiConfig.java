package com.inmobiliaria.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentación interactiva de la API REST (OpenAPI 3).
 *
 * Declara el esquema Bearer JWT para que, desde Swagger UI (/swagger-ui.html),
 * se pueda pulsar "Authorize", pegar el token obtenido en POST /api/auth/login
 * y probar los endpoints protegidos con las mismas reglas de rol de SecurityConfig.
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI inmobiliariaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sistema Web de Gestión Inmobiliaria (MVP)")
                        .description("API REST para la trazabilidad comercial: propiedades, clientes, contactos, "
                                + "visitas, operaciones de venta y alquiler, comisiones, dashboard e incidentes.")
                        .version("1.0"))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT,
                        new SecurityScheme()
                                .name(ESQUEMA_JWT)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
