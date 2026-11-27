package com.sigsu.backend.reaperturas.controllers;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.reaperturas.dtos.DecisionReaperturaRequest;
import com.sigsu.backend.reaperturas.dtos.ReaperturaResponse;
import com.sigsu.backend.reaperturas.services.ReaperturaService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/solicitudes/{solicitudId}/reaperturas")
public class ReaperturaController {

    private final ReaperturaService reaperturaService;

    public ReaperturaController(ReaperturaService reaperturaService) {
        this.reaperturaService = reaperturaService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Operation(summary = "Solicita la reapertura de una solicitud resuelta")
    public ResponseEntity<ReaperturaResponse> solicitar(@PathVariable Integer solicitudId,
                                                        @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reaperturaService.solicitar(solicitudId, user));
    }

    @PutMapping("/{reaperturaId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @Operation(summary = "Aprueba o rechaza una reapertura con su motivo")
    public ResponseEntity<ReaperturaResponse> decidir(@PathVariable Integer solicitudId,
                                                      @PathVariable Integer reaperturaId,
                                                      @Valid @RequestBody DecisionReaperturaRequest request,
                                                      @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.ok(reaperturaService.decidir(solicitudId, reaperturaId, request, user));
    }
}
