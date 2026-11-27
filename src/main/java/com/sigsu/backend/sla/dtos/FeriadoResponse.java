package com.sigsu.backend.sla.dtos;

import com.sigsu.backend.common.time.Tiempo;

import java.time.OffsetDateTime;
import java.util.List;

public class FeriadoResponse {

    private final Integer version;
    private final OffsetDateTime vigenteDesde;
    private final OffsetDateTime creadoEn;
    private final List<FeriadoItemResponse> feriados;

    public FeriadoResponse(Integer version, OffsetDateTime vigenteDesde, OffsetDateTime creadoEn,
                           List<FeriadoItemResponse> feriados) {
        this.version = version;
        this.vigenteDesde = vigenteDesde;
        this.creadoEn = creadoEn;
        this.feriados = feriados;
    }

    public static FeriadoResponse from(Integer version, OffsetDateTime vigenteDesde, OffsetDateTime creadoEn,
                                       List<FeriadoItemResponse> feriados) {
        return new FeriadoResponse(version, vigenteDesde, creadoEn, feriados);
    }

    public Integer getVersion() {
        return version;
    }

    public OffsetDateTime getVigenteDesde() {
        return vigenteDesde;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public List<FeriadoItemResponse> getFeriados() {
        return feriados;
    }
}
