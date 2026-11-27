package com.sigsu.backend.asignaciones.dtos;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.common.time.Tiempo;

import java.time.OffsetDateTime;

public class AsignacionResponse {

    private final Integer id;
    private final Integer solicitudId;
    private final String solicitudCodigo;
    private final Integer tecnicoId;
    private final String tecnicoNombre;
    private final Integer supervisorId;
    private final String supervisorNombre;
    private final OffsetDateTime asignadaEn;
    private final OffsetDateTime finalizadaEn;

    public AsignacionResponse(Integer id, Integer solicitudId, String solicitudCodigo, Integer tecnicoId,
                              String tecnicoNombre, Integer supervisorId, String supervisorNombre,
                              OffsetDateTime asignadaEn, OffsetDateTime finalizadaEn) {
        this.id = id;
        this.solicitudId = solicitudId;
        this.solicitudCodigo = solicitudCodigo;
        this.tecnicoId = tecnicoId;
        this.tecnicoNombre = tecnicoNombre;
        this.supervisorId = supervisorId;
        this.supervisorNombre = supervisorNombre;
        this.asignadaEn = asignadaEn;
        this.finalizadaEn = finalizadaEn;
    }

    public static AsignacionResponse from(AsignacionEntity asignacion) {
        return new AsignacionResponse(
                asignacion.getId(),
                asignacion.getSolicitud().getId(),
                asignacion.getSolicitud().getCodigo(),
                asignacion.getTecnico().getId(),
                asignacion.getTecnico().getNombres() + " " + asignacion.getTecnico().getApellidos(),
                asignacion.getSupervisor().getId(),
                asignacion.getSupervisor().getNombres() + " " + asignacion.getSupervisor().getApellidos(),
                Tiempo.aLima(asignacion.getAsignadaEn()),
                Tiempo.aLima(asignacion.getFinalizadaEn()));
    }

    public Integer getId() {
        return id;
    }

    public Integer getSolicitudId() {
        return solicitudId;
    }

    public String getSolicitudCodigo() {
        return solicitudCodigo;
    }

    public Integer getTecnicoId() {
        return tecnicoId;
    }

    public String getTecnicoNombre() {
        return tecnicoNombre;
    }

    public Integer getSupervisorId() {
        return supervisorId;
    }

    public String getSupervisorNombre() {
        return supervisorNombre;
    }

    public OffsetDateTime getAsignadaEn() {
        return asignadaEn;
    }

    public OffsetDateTime getFinalizadaEn() {
        return finalizadaEn;
    }
}
