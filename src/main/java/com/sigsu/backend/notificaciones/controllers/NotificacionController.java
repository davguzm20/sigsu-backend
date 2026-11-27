package com.sigsu.backend.notificaciones.controllers;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.notificaciones.dtos.NotificacionResponse;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @GetMapping
    @Operation(summary = "Lista las notificaciones del usuario autenticado")
    public ResponseEntity<List<NotificacionResponse>> listar(@AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.ok(notificacionService.listar(user));
    }

    @PutMapping("/{id}/leida")
    @Operation(summary = "Marca como leída una notificación propia")
    public ResponseEntity<NotificacionResponse> marcarLeida(@PathVariable Integer id,
                                                           @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.ok(notificacionService.marcarLeida(id, user));
    }
}
