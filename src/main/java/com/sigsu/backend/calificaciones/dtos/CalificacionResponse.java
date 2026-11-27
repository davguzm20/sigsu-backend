package com.sigsu.backend.calificaciones.dtos;

import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.common.time.Tiempo;

import java.time.OffsetDateTime;
import java.util.List;

public class CalificacionResponse {

    private final Integer solicitudId;
    private final Integer nota;
    private final String comentario;
    private final OffsetDateTime creadoEn;
    private final List<CalificacionItemResponse> historial;

    public CalificacionResponse(Integer solicitudId, Integer nota, String comentario, OffsetDateTime creadoEn,
                                List<CalificacionItemResponse> historial) {
        this.solicitudId = solicitudId;
        this.nota = nota;
        this.comentario = comentario;
        this.creadoEn = creadoEn;
        this.historial = historial;
    }

    public static CalificacionResponse from(Integer solicitudId, List<CalificacionEntity> calificaciones) {
        CalificacionEntity vigente = calificaciones.getLast();

        return new CalificacionResponse(
                solicitudId,
                vigente.getNota().intValue(),
                vigente.getComentario(),
                Tiempo.aLima(vigente.getCreadoEn()),
                calificaciones.stream().map(CalificacionItemResponse::from).toList());
    }

    public Integer getSolicitudId() {
        return solicitudId;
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

    public List<CalificacionItemResponse> getHistorial() {
        return historial;
    }
}
