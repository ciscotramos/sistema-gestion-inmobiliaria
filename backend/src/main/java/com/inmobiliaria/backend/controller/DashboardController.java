package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.DashboardAdminDTO;
import com.inmobiliaria.backend.dto.DashboardAgenteDTO;
import com.inmobiliaria.backend.model.Usuario;
import com.inmobiliaria.backend.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para los Dashboards de Gestión Inmobiliaria Century 21.
 * - /api/dashboard/admin: Consolidado gerencial exclusivo para ADMIN.
 * - /api/dashboard/agente: Consolidado personal exclusivo para AGENTE (Anti-IDOR).
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * Retorna el consolidado analítico del Dashboard Gerencial.
     * Exclusivo para usuarios con rol ADMIN.
     */
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DashboardAdminDTO> getDashboardAdmin(Authentication authentication) {
        return ResponseEntity.ok(dashboardService.obtenerDashboardAdmin());
    }

    /**
     * Retorna el consolidado analítico del Dashboard Personal del Agente.
     * Exclusivo para usuarios con rol AGENTE.
     * Anti-IDOR: El identificador del agente se extrae obligatoriamente del token JWT verificado en sesión.
     */
    @GetMapping("/agente")
    @PreAuthorize("hasRole('AGENTE')")
    public ResponseEntity<DashboardAgenteDTO> getDashboardAgente(Authentication authentication) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(dashboardService.obtenerDashboardAgente(usuario.getId()));
    }
}
