package com.sigsu.backend.reaperturas.entities;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "reaperturas")
public class ReaperturaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitud_id", nullable = false)
    private SolicitudEntity solicitud;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoReaperturaEnum estado;

    @Column(name = "solicitada_en", nullable = false)
    private LocalDateTime solicitadaEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supervisor_id")
    private UsuarioEntity supervisor;

    @Column(name = "decidida_en")
    private LocalDateTime decididaEn;

    @Column(name = "motivo_decision", length = 250)
    private String motivoDecision;

    @Column(name = "solucion_anterior", columnDefinition = "TEXT")
    private String solucionAnterior;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_anterior_id")
    private UsuarioEntity tecnicoAnterior;

    public Integer getId() {
        return id;
    }

    public SolicitudEntity getSolicitud() {
        return solicitud;
    }

    public void setSolicitud(SolicitudEntity solicitud) {
        this.solicitud = solicitud;
    }

    public EstadoReaperturaEnum getEstado() {
        return estado;
    }

    public void setEstado(EstadoReaperturaEnum estado) {
        this.estado = estado;
    }

    public LocalDateTime getSolicitadaEn() {
        return solicitadaEn;
    }

    public void setSolicitadaEn(LocalDateTime solicitadaEn) {
        this.solicitadaEn = solicitadaEn;
    }

    public UsuarioEntity getSupervisor() {
        return supervisor;
    }

    public void setSupervisor(UsuarioEntity supervisor) {
        this.supervisor = supervisor;
    }

    public LocalDateTime getDecididaEn() {
        return decididaEn;
    }

    public void setDecididaEn(LocalDateTime decididaEn) {
        this.decididaEn = decididaEn;
    }

    public String getMotivoDecision() {
        return motivoDecision;
    }

    public void setMotivoDecision(String motivoDecision) {
        this.motivoDecision = motivoDecision;
    }

    public String getSolucionAnterior() {
        return solucionAnterior;
    }

    public void setSolucionAnterior(String solucionAnterior) {
        this.solucionAnterior = solucionAnterior;
    }

    public UsuarioEntity getTecnicoAnterior() {
        return tecnicoAnterior;
    }

    public void setTecnicoAnterior(UsuarioEntity tecnicoAnterior) {
        this.tecnicoAnterior = tecnicoAnterior;
    }
}
