package com.sigsu.backend.sla.controllers;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.sla.dtos.PoliticaRequest;
import com.sigsu.backend.sla.dtos.PoliticaResponse;
import com.sigsu.backend.sla.services.PoliticaService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/politicas")
public class PoliticaController {

    private final PoliticaService politicaService;

    public PoliticaController(PoliticaService politicaService) {
        this.politicaService = politicaService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Devuelve la versión vigente de la política de plazos")
    public ResponseEntity<PoliticaResponse> consultar() {
        return ResponseEntity.ok(politicaService.consultar());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crea una versión nueva e inmutable de la política de plazos")
    public ResponseEntity<PoliticaResponse> crear(@Valid @RequestBody PoliticaRequest request,
                                                  @AuthenticationPrincipal UsuarioEntity user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(politicaService.crear(request, user));
    }
}
