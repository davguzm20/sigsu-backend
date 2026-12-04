package com.sigsu.backend.solicitudes.dtos;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;

import java.time.OffsetDateTime;

public class HistorialEstadoResponse {

    private final Integer id;
    private final String tipo;
    private final String estadoOrigen;
    private final String estadoDestino;
    private final Integer actorId;
    private final String actorNombre;
    private final OffsetDateTime cambiadoEn;
    private final String observacion;
    private final Integer tecnicoId;
    private final String tecnicoNombre;
    private final OffsetDateTime asignadaEn;
    private final OffsetDateTime finalizadaEn;

    public HistorialEstadoResponse(Integer id, String tipo, String estadoOrigen, String estadoDestino,
                                   Integer actorId, String actorNombre, OffsetDateTime cambiadoEn,
                                   String observacion, Integer tecnicoId, String tecnicoNombre,
                                   OffsetDateTime asignadaEn, OffsetDateTime finalizadaEn) {
        this.id = id;
        this.tipo = tipo;
        this.estadoOrigen = estadoOrigen;
        this.estadoDestino = estadoDestino;
        this.actorId = actorId;
        this.actorNombre = actorNombre;
        this.cambiadoEn = cambiadoEn;
        this.observacion = observacion;
        this.tecnicoId = tecnicoId;
        this.tecnicoNombre = tecnicoNombre;
        this.asignadaEn = asignadaEn;
        this.finalizadaEn = finalizadaEn;
    }

    public static HistorialEstadoResponse from(HistorialEstadoEntity historial) {
        return new HistorialEstadoResponse(
                historial.getId(),
                "ESTADO",
                historial.getEstadoOrigen() == null ? null : historial.getEstadoOrigen().name(),
                historial.getEstadoDestino().name(),
                historial.getActor().getId(),
                historial.getActor().getNombres() + " " + historial.getActor().getApellidos(),
                Tiempo.aLima(historial.getCambiadoEn()),
                historial.getObservacion(),
                null,
                null,
                null,
                null);
    }

    public static HistorialEstadoResponse fromAsignacion(AsignacionEntity asignacion) {
        return new HistorialEstadoResponse(
                asignacion.getId(),
                "ASIGNACION",
                null,
                null,
                asignacion.getSupervisor() == null ? null : asignacion.getSupervisor().getId(),
                asignacion.getSupervisor() == null ? null
                        : asignacion.getSupervisor().getNombres() + " " + asignacion.getSupervisor().getApellidos(),
                Tiempo.aLima(asignacion.getAsignadaEn()),
                "Asignación de técnico",
                asignacion.getTecnico() == null ? null : asignacion.getTecnico().getId(),
                asignacion.getTecnico() == null ? null
                        : asignacion.getTecnico().getNombres() + " " + asignacion.getTecnico().getApellidos(),
                Tiempo.aLima(asignacion.getAsignadaEn()),
                Tiempo.aLima(asignacion.getFinalizadaEn()));
    }

    public Integer getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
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

    public Integer getTecnicoId() {
        return tecnicoId;
    }

    public String getTecnicoNombre() {
        return tecnicoNombre;
    }

    public OffsetDateTime getAsignadaEn() {
        return asignadaEn;
    }

    public OffsetDateTime getFinalizadaEn() {
        return finalizadaEn;
    }
}
