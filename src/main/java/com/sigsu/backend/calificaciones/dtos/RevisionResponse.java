package com.sigsu.backend.calificaciones.dtos;

import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.common.time.Tiempo;

import java.time.OffsetDateTime;

public class RevisionResponse {

    private final Integer id;
    private final Integer solicitudId;
    private final String solicitudCodigo;
    private final String causa;
    private final String accion;
    private final OffsetDateTime venceEn;
    private final OffsetDateTime creadoEn;
    private final OffsetDateTime cerradaEn;
    private final Integer supervisorId;
    private final String supervisorNombre;

    public RevisionResponse(Integer id, Integer solicitudId, String solicitudCodigo, String causa, String accion,
                            OffsetDateTime venceEn, OffsetDateTime creadoEn, OffsetDateTime cerradaEn,
                            Integer supervisorId, String supervisorNombre) {
        this.id = id;
        this.solicitudId = solicitudId;
        this.solicitudCodigo = solicitudCodigo;
        this.causa = causa;
        this.accion = accion;
        this.venceEn = venceEn;
        this.creadoEn = creadoEn;
        this.cerradaEn = cerradaEn;
        this.supervisorId = supervisorId;
        this.supervisorNombre = supervisorNombre;
    }

    public static RevisionResponse from(RevisionEntity revision) {
        return new RevisionResponse(
                revision.getId(),
                revision.getSolicitud().getId(),
                revision.getSolicitud().getCodigo(),
                revision.getCausa(),
                revision.getAccion(),
                Tiempo.aLima(revision.getVenceEn()),
                Tiempo.aLima(revision.getCreadoEn()),
                Tiempo.aLima(revision.getCerradaEn()),
                revision.getSupervisor() == null ? null : revision.getSupervisor().getId(),
                revision.getSupervisor() == null ? null
                        : revision.getSupervisor().getNombres() + " " + revision.getSupervisor().getApellidos());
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

    public String getCausa() {
        return causa;
    }

    public String getAccion() {
        return accion;
    }

    public OffsetDateTime getVenceEn() {
        return venceEn;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public OffsetDateTime getCerradaEn() {
        return cerradaEn;
    }

    public Integer getSupervisorId() {
        return supervisorId;
    }

    public String getSupervisorNombre() {
        return supervisorNombre;
    }
}
