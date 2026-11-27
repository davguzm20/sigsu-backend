package com.sigsu.backend.sla.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class FeriadoItemRequest {

    @NotNull(message = "La fecha del feriado es obligatoria")
    private LocalDate fecha;

    @NotBlank(message = "El nombre del feriado es obligatorio")
    @Size(max = 150, message = "El nombre del feriado no puede superar los 150 caracteres")
    private String nombre;

    public FeriadoItemRequest() {
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
