package com.sigsu.backend.sla.dtos;

import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.common.time.Tiempo;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public class PoliticaResponse {

    private final Integer id;
    private final Integer version;
    private final OffsetDateTime vigenteDesde;
    private final LocalTime inicioManana;
    private final LocalTime finManana;
    private final LocalTime inicioTarde;
    private final LocalTime finTarde;
    private final Integer administradorId;
    private final String administradorNombre;
    private final OffsetDateTime creadoEn;
    private final List<PoliticaPlazoResponse> plazos;

    public PoliticaResponse(Integer id, Integer version, OffsetDateTime vigenteDesde, LocalTime inicioManana,
                            LocalTime finManana, LocalTime inicioTarde, LocalTime finTarde, Integer administradorId,
                            String administradorNombre, OffsetDateTime creadoEn, List<PoliticaPlazoResponse> plazos) {
        this.id = id;
        this.version = version;
        this.vigenteDesde = vigenteDesde;
        this.inicioManana = inicioManana;
        this.finManana = finManana;
        this.inicioTarde = inicioTarde;
        this.finTarde = finTarde;
        this.administradorId = administradorId;
        this.administradorNombre = administradorNombre;
        this.creadoEn = creadoEn;
        this.plazos = plazos;
    }

    public static PoliticaResponse from(PoliticaEntity politica, List<PoliticaPlazoResponse> plazos) {
        return new PoliticaResponse(
                politica.getId(),
                politica.getVersion(),
                Tiempo.aLima(politica.getVigenteDesde()),
                politica.getInicioManana(),
                politica.getFinManana(),
                politica.getInicioTarde(),
                politica.getFinTarde(),
                politica.getAdministrador() == null ? null : politica.getAdministrador().getId(),
                politica.getAdministrador() == null ? null
                        : politica.getAdministrador().getNombres() + " " + politica.getAdministrador().getApellidos(),
                Tiempo.aLima(politica.getCreadoEn()),
                plazos);
    }

    public Integer getId() {
        return id;
    }

    public Integer getVersion() {
        return version;
    }

    public OffsetDateTime getVigenteDesde() {
        return vigenteDesde;
    }

    public LocalTime getInicioManana() {
        return inicioManana;
    }

    public LocalTime getFinManana() {
        return finManana;
    }

    public LocalTime getInicioTarde() {
        return inicioTarde;
    }

    public LocalTime getFinTarde() {
        return finTarde;
    }

    public Integer getAdministradorId() {
        return administradorId;
    }

    public String getAdministradorNombre() {
        return administradorNombre;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public List<PoliticaPlazoResponse> getPlazos() {
        return plazos;
    }
}
