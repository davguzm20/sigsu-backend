package com.sigsu.backend.sla.controllers;

import com.sigsu.backend.sla.dtos.FeriadoResponse;
import com.sigsu.backend.sla.dtos.FeriadoVersionRequest;
import com.sigsu.backend.sla.services.FeriadoService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/feriados")
public class FeriadoController {

    private final FeriadoService feriadoService;

    public FeriadoController(FeriadoService feriadoService) {
        this.feriadoService = feriadoService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Devuelve la versión vigente del calendario de feriados")
    public ResponseEntity<FeriadoResponse> consultar() {
        return ResponseEntity.ok(feriadoService.consultar());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crea una versión nueva e inmutable del calendario de feriados")
    public ResponseEntity<FeriadoResponse> crear(@Valid @RequestBody FeriadoVersionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feriadoService.crear(request));
    }

    @DeleteMapping("/{fecha}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crea una versión nueva del calendario sin la fecha indicada")
    public ResponseEntity<FeriadoResponse> eliminar(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(feriadoService.eliminar(fecha));
    }
}
