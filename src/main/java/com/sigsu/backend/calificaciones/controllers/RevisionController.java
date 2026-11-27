package com.sigsu.backend.calificaciones.controllers;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.dtos.CerrarRevisionRequest;
import com.sigsu.backend.calificaciones.dtos.RevisionResponse;
import com.sigsu.backend.calificaciones.services.RevisionService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/revisiones")
public class RevisionController {

    private final RevisionService revisionService;

    public RevisionController(RevisionService revisionService) {
        this.revisionService = revisionService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    @Operation(summary = "Devuelve las revisiones abiertas por calificaciones bajas")
    public ResponseEntity<List<RevisionResponse>> listar() {
        return ResponseEntity.ok(revisionService.listarAbiertas());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @Operation(summary = "Cierra una revisión con su causa y acción correctiva")
    public ResponseEntity<RevisionResponse> cerrar(@PathVariable Integer id,
                                                   @Valid @RequestBody CerrarRevisionRequest request,
                                                   @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.ok(revisionService.cerrar(id, request, user));
    }
}
