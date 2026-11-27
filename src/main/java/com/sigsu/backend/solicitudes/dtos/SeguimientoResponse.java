package com.sigsu.backend.solicitudes.dtos;

import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.solicitudes.entities.SeguimientoEntity;

import java.time.OffsetDateTime;

public class SeguimientoResponse {

    private final Integer id;
    private final String tipo;
    private final String contenido;
    private final Integer autorId;
    private final String autorNombre;
    private final OffsetDateTime creadoEn;

    public SeguimientoResponse(Integer id, String tipo, String contenido, Integer autorId, String autorNombre,
                               OffsetDateTime creadoEn) {
        this.id = id;
        this.tipo = tipo;
        this.contenido = contenido;
        this.autorId = autorId;
        this.autorNombre = autorNombre;
        this.creadoEn = creadoEn;
    }

    public static SeguimientoResponse from(SeguimientoEntity seguimiento) {
        return new SeguimientoResponse(
                seguimiento.getId(),
                seguimiento.getTipo().name(),
                seguimiento.getContenido(),
                seguimiento.getAutor().getId(),
                seguimiento.getAutor().getNombres() + " " + seguimiento.getAutor().getApellidos(),
                Tiempo.aLima(seguimiento.getCreadoEn()));
    }

    public Integer getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getContenido() {
        return contenido;
    }

    public Integer getAutorId() {
        return autorId;
    }

    public String getAutorNombre() {
        return autorNombre;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }
}
