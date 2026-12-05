package com.sigsu.backend.calificaciones.dtos;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.common.time.Tiempo;

import java.time.OffsetDateTime;

public class CalificacionItemResponse {

    private final Integer nota;
    private final String comentario;
    private final Integer autorId;
    private final String autorNombre;
    private final OffsetDateTime creadoEn;

    public CalificacionItemResponse(Integer nota, String comentario, Integer autorId, String autorNombre,
                                    OffsetDateTime creadoEn) {
        this.nota = nota;
        this.comentario = comentario;
        this.autorId = autorId;
        this.autorNombre = autorNombre;
        this.creadoEn = creadoEn;
    }

    public static CalificacionItemResponse from(CalificacionEntity calificacion) {
        UsuarioEntity autor = calificacion.getSolicitud() == null ? null
                : calificacion.getSolicitud().getSolicitante();

        return new CalificacionItemResponse(
                calificacion.getNota().intValue(),
                calificacion.getComentario(),
                autor == null ? null : autor.getId(),
                autor == null ? null : autor.getNombres() + " " + autor.getApellidos(),
                Tiempo.aLima(calificacion.getCreadoEn()));
    }

    public Integer getNota() {
        return nota;
    }

    public String getComentario() {
        return comentario;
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
