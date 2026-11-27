package com.sigsu.backend.reaperturas.dtos;

import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.reaperturas.entities.ReaperturaEntity;

import java.time.OffsetDateTime;

public class ReaperturaResponse {

    private final Integer id;
    private final Integer solicitudId;
    private final String solicitudCodigo;
    private final String estado;
    private final OffsetDateTime solicitadaEn;
    private final Integer supervisorId;
    private final String supervisorNombre;
    private final OffsetDateTime decididaEn;
    private final String motivoDecision;
    private final String solucionAnterior;
    private final Integer tecnicoAnteriorId;
    private final String tecnicoAnteriorNombre;

    public ReaperturaResponse(Integer id, Integer solicitudId, String solicitudCodigo, String estado,
                              OffsetDateTime solicitadaEn, Integer supervisorId, String supervisorNombre,
                              OffsetDateTime decididaEn, String motivoDecision, String solucionAnterior,
                              Integer tecnicoAnteriorId, String tecnicoAnteriorNombre) {
        this.id = id;
        this.solicitudId = solicitudId;
        this.solicitudCodigo = solicitudCodigo;
        this.estado = estado;
        this.solicitadaEn = solicitadaEn;
        this.supervisorId = supervisorId;
        this.supervisorNombre = supervisorNombre;
        this.decididaEn = decididaEn;
        this.motivoDecision = motivoDecision;
        this.solucionAnterior = solucionAnterior;
        this.tecnicoAnteriorId = tecnicoAnteriorId;
        this.tecnicoAnteriorNombre = tecnicoAnteriorNombre;
    }

    public static ReaperturaResponse from(ReaperturaEntity reapertura) {
        return new ReaperturaResponse(
                reapertura.getId(),
                reapertura.getSolicitud().getId(),
                reapertura.getSolicitud().getCodigo(),
                reapertura.getEstado().name(),
                Tiempo.aLima(reapertura.getSolicitadaEn()),
                reapertura.getSupervisor() == null ? null : reapertura.getSupervisor().getId(),
                reapertura.getSupervisor() == null ? null
                        : reapertura.getSupervisor().getNombres() + " " + reapertura.getSupervisor().getApellidos(),
                Tiempo.aLima(reapertura.getDecididaEn()),
                reapertura.getMotivoDecision(),
                reapertura.getSolucionAnterior(),
                reapertura.getTecnicoAnterior() == null ? null : reapertura.getTecnicoAnterior().getId(),
                reapertura.getTecnicoAnterior() == null ? null
                        : reapertura.getTecnicoAnterior().getNombres() + " " + reapertura.getTecnicoAnterior().getApellidos());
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

    public String getEstado() {
        return estado;
    }

    public OffsetDateTime getSolicitadaEn() {
        return solicitadaEn;
    }

    public Integer getSupervisorId() {
        return supervisorId;
    }

    public String getSupervisorNombre() {
        return supervisorNombre;
    }

    public OffsetDateTime getDecididaEn() {
        return decididaEn;
    }

    public String getMotivoDecision() {
        return motivoDecision;
    }

    public String getSolucionAnterior() {
        return solucionAnterior;
    }

    public Integer getTecnicoAnteriorId() {
        return tecnicoAnteriorId;
    }

    public String getTecnicoAnteriorNombre() {
        return tecnicoAnteriorNombre;
    }
}
