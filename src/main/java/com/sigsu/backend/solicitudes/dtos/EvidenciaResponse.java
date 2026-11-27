package com.sigsu.backend.solicitudes.dtos;

import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.solicitudes.entities.EvidenciaEntity;

import java.time.OffsetDateTime;

public class EvidenciaResponse {

    private final Integer id;
    private final Integer solicitudId;
    private final Integer seguimientoId;
    private final String nombreArchivo;
    private final String tipoMime;
    private final Long tamanoBytes;
    private final String archivoUrl;
    private final Integer autorId;
    private final String autorNombre;
    private final OffsetDateTime creadoEn;

    public EvidenciaResponse(Integer id, Integer solicitudId, Integer seguimientoId, String nombreArchivo,
                             String tipoMime, Long tamanoBytes, String archivoUrl, Integer autorId,
                             String autorNombre, OffsetDateTime creadoEn) {
        this.id = id;
        this.solicitudId = solicitudId;
        this.seguimientoId = seguimientoId;
        this.nombreArchivo = nombreArchivo;
        this.tipoMime = tipoMime;
        this.tamanoBytes = tamanoBytes;
        this.archivoUrl = archivoUrl;
        this.autorId = autorId;
        this.autorNombre = autorNombre;
        this.creadoEn = creadoEn;
    }

    public static EvidenciaResponse from(EvidenciaEntity evidencia) {
        return new EvidenciaResponse(
                evidencia.getId(),
                evidencia.getSolicitud().getId(),
                evidencia.getSeguimiento() == null ? null : evidencia.getSeguimiento().getId(),
                evidencia.getNombreArchivo(),
                evidencia.getTipoMime(),
                evidencia.getTamanoBytes(),
                evidencia.getArchivoUrl(),
                evidencia.getAutor().getId(),
                evidencia.getAutor().getNombres() + " " + evidencia.getAutor().getApellidos(),
                Tiempo.aLima(evidencia.getCreadoEn()));
    }

    public Integer getId() {
        return id;
    }

    public Integer getSolicitudId() {
        return solicitudId;
    }

    public Integer getSeguimientoId() {
        return seguimientoId;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public String getTipoMime() {
        return tipoMime;
    }

    public Long getTamanoBytes() {
        return tamanoBytes;
    }

    public String getArchivoUrl() {
        return archivoUrl;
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
