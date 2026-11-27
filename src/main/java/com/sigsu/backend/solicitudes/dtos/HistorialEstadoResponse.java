package com.sigsu.backend.solicitudes.dtos;

import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;

import java.time.OffsetDateTime;

public class HistorialEstadoResponse {

    private final Integer id;
    private final String estadoOrigen;
    private final String estadoDestino;
    private final Integer actorId;
    private final String actorNombre;
    private final OffsetDateTime cambiadoEn;
    private final String observacion;

    public HistorialEstadoResponse(Integer id, String estadoOrigen, String estadoDestino, Integer actorId,
                                   String actorNombre, OffsetDateTime cambiadoEn, String observacion) {
        this.id = id;
        this.estadoOrigen = estadoOrigen;
        this.estadoDestino = estadoDestino;
        this.actorId = actorId;
        this.actorNombre = actorNombre;
        this.cambiadoEn = cambiadoEn;
        this.observacion = observacion;
    }

    public static HistorialEstadoResponse from(HistorialEstadoEntity historial) {
        return new HistorialEstadoResponse(
                historial.getId(),
                historial.getEstadoOrigen() == null ? null : historial.getEstadoOrigen().name(),
                historial.getEstadoDestino().name(),
                historial.getActor().getId(),
                historial.getActor().getNombres() + " " + historial.getActor().getApellidos(),
                Tiempo.aLima(historial.getCambiadoEn()),
                historial.getObservacion());
    }

    public Integer getId() {
        return id;
    }

    public String getEstadoOrigen() {
        return estadoOrigen;
    }

    public String getEstadoDestino() {
        return estadoDestino;
    }

    public Integer getActorId() {
        return actorId;
    }

    public String getActorNombre() {
        return actorNombre;
    }

    public OffsetDateTime getCambiadoEn() {
        return cambiadoEn;
    }

    public String getObservacion() {
        return observacion;
    }
}
