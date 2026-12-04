package com.inmobiliaria.backend.config;

import com.inmobiliaria.backend.repository.UsuarioRepository;
import com.inmobiliaria.backend.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** Orígenes permitidos por CORS (app.cors.allowed-origins / CORS_ALLOWED_ORIGINS). */
    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}")
    private List<String> allowedOrigins;

    private final UsuarioRepository usuarioRepository;

    public SecurityConfig(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> usuarioRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con email: " + username));
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Orígenes permitidos (CORS)
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With", "Origin"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthFilter
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Permitir preflight OPTIONS para CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Rutas públicas
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/public/**").permitAll()
                        // Documentación interactiva de la API (Swagger UI y especificación OpenAPI)
                        .requestMatchers(HttpMethod.GET, "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // Endpoints de observabilidad permitidos únicamente para healthcheck y scraping Prometheus
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**", "/actuator/prometheus").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/distritos/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/caracteristicas/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/propiedades/**").permitAll()
                        // Rutas protegidas por RBAC
                        .requestMatchers(HttpMethod.POST, "/api/distritos/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/caracteristicas/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/caracteristicas/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/propiedades/*/imagenes/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.DELETE, "/api/propiedades/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/propiedades/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/propiedades/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/propiedades/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Reportes gerenciales
                        .requestMatchers("/api/reportes/**").hasRole("ADMIN")
                        .requestMatchers("/api/agente/**").hasAnyRole("ADMIN", "AGENTE")
                        // Rutas del módulo de tickets (ITIL)
                        .requestMatchers(HttpMethod.GET, "/api/tickets/catalogos/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.GET, "/api/tickets/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.POST, "/api/tickets").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/tickets/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/tickets/**").hasRole("ADMIN")
                        // Rutas del módulo de clientes
                        .requestMatchers(HttpMethod.GET, "/api/clientes/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.POST, "/api/clientes").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/clientes/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.DELETE, "/api/clientes/**").hasRole("ADMIN")
                        // Rutas del módulo de contactos y seguimientos
                        .requestMatchers(HttpMethod.GET, "/api/contactos/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/contactos/*/asignar").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/contactos/*/estado").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.POST, "/api/contactos/*/seguimientos").hasAnyRole("ADMIN", "AGENTE")
                        // Rutas del módulo de solicitudes de visita
                        .requestMatchers(HttpMethod.GET, "/api/visitas/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/visitas/*/estado").hasAnyRole("ADMIN", "AGENTE")
                        // Rutas del módulo de operaciones
                        .requestMatchers(HttpMethod.GET, "/api/operaciones/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.POST, "/api/operaciones").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/operaciones/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/operaciones/*/estado").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.DELETE, "/api/operaciones/**").hasRole("ADMIN")
                        // Rutas del módulo de alquileres
                        .requestMatchers(HttpMethod.GET, "/api/alquileres/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.POST, "/api/alquileres").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/alquileres/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/alquileres/*/estado").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.DELETE, "/api/alquileres/**").hasRole("ADMIN")
                        // Rutas del módulo de comisiones
                        .requestMatchers(HttpMethod.GET, "/api/comisiones/**").hasAnyRole("ADMIN", "AGENTE")
                        .requestMatchers(HttpMethod.POST, "/api/comisiones").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/comisiones/*/pagar").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/comisiones/*/cancelar").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/comisiones/**").hasRole("ADMIN")
                        // Rutas del dashboard gerencial y del agente
                        .requestMatchers("/api/dashboard/admin").hasRole("ADMIN")
                        .requestMatchers("/api/dashboard/agente").hasRole("AGENTE")
                        // Cualquier otra petición debe estar autenticada
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setContentType("application/json;charset=UTF-8");
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.getWriter().write(String.format(
                                    "{\"timestamp\":\"%s\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Acceso no autorizado: token ausente o inválido\",\"path\":\"%s\"}",
                                    LocalDateTime.now(), request.getRequestURI()
                            ));
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setContentType("application/json;charset=UTF-8");
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.getWriter().write(String.format(
                                    "{\"timestamp\":\"%s\",\"status\":403,\"error\":\"Forbidden\",\"message\":\"Acceso denegado: no cuenta con los permisos necesarios para este recurso\",\"path\":\"%s\"}",
                                    LocalDateTime.now(), request.getRequestURI()
                            ));
                        })
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
