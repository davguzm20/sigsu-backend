package com.sigsu.backend.sla.dtos;

import java.time.LocalDate;

public class FeriadoItemResponse {

    private final LocalDate fecha;
    private final String nombre;

    public FeriadoItemResponse(LocalDate fecha, String nombre) {
        this.fecha = fecha;
        this.nombre = nombre;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getNombre() {
        return nombre;
    }
}
