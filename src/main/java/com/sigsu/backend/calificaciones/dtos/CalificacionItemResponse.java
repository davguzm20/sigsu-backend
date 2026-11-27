package com.sigsu.backend.calificaciones.dtos;

import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.common.time.Tiempo;

import java.time.OffsetDateTime;

public class CalificacionItemResponse {

    private final Integer nota;
    private final String comentario;
    private final OffsetDateTime creadoEn;

    public CalificacionItemResponse(Integer nota, String comentario, OffsetDateTime creadoEn) {
        this.nota = nota;
        this.comentario = comentario;
        this.creadoEn = creadoEn;
    }

    public static CalificacionItemResponse from(CalificacionEntity calificacion) {
        return new CalificacionItemResponse(
                calificacion.getNota().intValue(),
                calificacion.getComentario(),
                Tiempo.aLima(calificacion.getCreadoEn()));
    }

    public Integer getNota() {
        return nota;
    }

    public String getComentario() {
        return comentario;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }
}
