package com.inmobiliaria.backend.controller;

import com.inmobiliaria.backend.dto.ContactoPublicCreateDTO;
import com.inmobiliaria.backend.dto.ContactoResponseDTO;
import com.inmobiliaria.backend.dto.SolicitudVisitaPublicDTO;
import com.inmobiliaria.backend.dto.SolicitudVisitaResponseDTO;
import com.inmobiliaria.backend.service.ContactoService;
import com.inmobiliaria.backend.service.SolicitudVisitaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final ContactoService contactoService;
    private final SolicitudVisitaService solicitudVisitaService;

    public PublicController(
            ContactoService contactoService,
            SolicitudVisitaService solicitudVisitaService
    ) {
        this.contactoService = contactoService;
        this.solicitudVisitaService = solicitudVisitaService;
    }

    /**
     * Health check público del servicio.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> publicStatus() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "message", "Portal inmobiliario disponible para navegación pública sin autenticación",
                "loginRequired", false
        ));
    }

    /**
     * Registro público de contacto general o desde propiedad.
     */
    @PostMapping("/contactos")
    public ResponseEntity<ContactoResponseDTO> registrarContacto(
            @Valid @RequestBody ContactoPublicCreateDTO dto
    ) {
        ContactoResponseDTO creado = contactoService.crearContactoPublico(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Registro público de solicitud de visita a una propiedad.
     */
    @PostMapping("/visitas")
    public ResponseEntity<SolicitudVisitaResponseDTO> registrarVisita(
            @Valid @RequestBody SolicitudVisitaPublicDTO dto
    ) {
        SolicitudVisitaResponseDTO creado = solicitudVisitaService.crearSolicitudVisitaPublica(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}
