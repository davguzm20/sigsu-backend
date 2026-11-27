package com.sigsu.backend.calificaciones.controllers;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.dtos.CalificacionRequest;
import com.sigsu.backend.calificaciones.dtos.CalificacionResponse;
import com.sigsu.backend.calificaciones.services.CalificacionService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/solicitudes/{solicitudId}/calificacion")
public class CalificacionController {

    private final CalificacionService calificacionService;

    public CalificacionController(CalificacionService calificacionService) {
        this.calificacionService = calificacionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Operation(summary = "Registra la primera calificación de una solicitud resuelta")
    public ResponseEntity<CalificacionResponse> registrar(@PathVariable Integer solicitudId,
                                                         @Valid @RequestBody CalificacionRequest request,
                                                         @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(calificacionService.registrar(solicitudId, request, user));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SOLICITANTE', 'SUPERVISOR')")
    @Operation(summary = "Devuelve la calificación vigente y su historial")
    public ResponseEntity<CalificacionResponse> consultar(@PathVariable Integer solicitudId,
                                                          @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.ok(calificacionService.consultar(solicitudId, user));
    }

    @PutMapping
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Operation(summary = "Agrega una nueva versión de la calificación dentro del plazo")
    public ResponseEntity<CalificacionResponse> editar(@PathVariable Integer solicitudId,
                                                       @Valid @RequestBody CalificacionRequest request,
                                                       @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.ok(calificacionService.editar(solicitudId, request, user));
    }
}
