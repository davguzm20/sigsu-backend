package com.sigsu.backend.solicitudes.dtos;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.calificaciones.dtos.CalificacionItemResponse;
import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.catalogos.entities.AreaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

public class SolicitudResponse {

    private final Integer id;
    private final String codigo;
    private final String estado;
    private final String titulo;
    private final String descripcion;
    private final String ubicacion;
    private final Integer solicitanteId;
    private final String solicitanteNombre;
    private final String vinculoSolicitante;
    private final Integer categoriaId;
    private final String categoriaNombre;
    private final Integer prioridadId;
    private final String prioridadNombre;
    private final Integer areaId;
    private final String areaNombre;
    private final Integer responsableId;
    private final String responsableNombre;
    private final String solucion;
    private final OffsetDateTime limiteRevision;
    private final OffsetDateTime limiteResolucion;
    private final Boolean plazoIncumplido;
    private final String tipoCierre;
    private final Integer solicitudPrincipalId;
    private final String solicitudPrincipalCodigo;
    private final CalificacionItemResponse calificacion;
    private final Boolean reaperturaPendiente;
    private final Integer reaperturaId;
    private final OffsetDateTime resueltaEn;
    private final OffsetDateTime cerradaEn;
    private final OffsetDateTime creadoEn;
    private final OffsetDateTime actualizadoEn;

    public SolicitudResponse(Integer id, String codigo, String estado, String titulo, String descripcion,
                             String ubicacion, Integer solicitanteId, String solicitanteNombre, String vinculoSolicitante,
                             Integer categoriaId, String categoriaNombre, Integer prioridadId, String prioridadNombre,
                             Integer areaId, String areaNombre, Integer responsableId, String responsableNombre,
                             String solucion, OffsetDateTime limiteRevision, OffsetDateTime limiteResolucion,
                             Boolean plazoIncumplido, String tipoCierre, Integer solicitudPrincipalId,
                             String solicitudPrincipalCodigo,
                             CalificacionItemResponse calificacion, Boolean reaperturaPendiente, Integer reaperturaId,
                             OffsetDateTime resueltaEn, OffsetDateTime cerradaEn, OffsetDateTime creadoEn,
                             OffsetDateTime actualizadoEn) {
        this.id = id;
        this.codigo = codigo;
        this.estado = estado;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.ubicacion = ubicacion;
        this.solicitanteId = solicitanteId;
        this.solicitanteNombre = solicitanteNombre;
        this.vinculoSolicitante = vinculoSolicitante;
        this.categoriaId = categoriaId;
        this.categoriaNombre = categoriaNombre;
        this.prioridadId = prioridadId;
        this.prioridadNombre = prioridadNombre;
        this.areaId = areaId;
        this.areaNombre = areaNombre;
        this.responsableId = responsableId;
        this.responsableNombre = responsableNombre;
        this.solucion = solucion;
        this.limiteRevision = limiteRevision;
        this.limiteResolucion = limiteResolucion;
        this.plazoIncumplido = plazoIncumplido;
        this.tipoCierre = tipoCierre;
        this.solicitudPrincipalId = solicitudPrincipalId;
        this.solicitudPrincipalCodigo = solicitudPrincipalCodigo;
        this.calificacion = calificacion;
        this.reaperturaPendiente = reaperturaPendiente;
        this.reaperturaId = reaperturaId;
        this.resueltaEn = resueltaEn;
        this.cerradaEn = cerradaEn;
        this.creadoEn = creadoEn;
        this.actualizadoEn = actualizadoEn;
    }

    public static SolicitudResponse from(SolicitudEntity solicitud, AsignacionEntity asignacion,
                                         LocalDateTime limiteRevision, LocalDateTime limiteResolucion,
                                         boolean plazoIncumplido, CalificacionEntity calificacion,
                                         Integer reaperturaId) {
        boolean reaperturaPendiente = reaperturaId != null;
        CategoriaEntity categoria = solicitud.getCategoria();
        PrioridadEntity prioridad = solicitud.getPrioridad();
        AreaEntity area = solicitud.getArea();
        SolicitudEntity principal = solicitud.getSolicitudPrincipal();

        return new SolicitudResponse(
                solicitud.getId(),
                solicitud.getCodigo(),
                solicitud.getEstado().name(),
                solicitud.getTitulo(),
                solicitud.getDescripcion(),
                solicitud.getUbicacion(),
                solicitud.getSolicitante().getId(),
                solicitud.getSolicitante().getNombres() + " " + solicitud.getSolicitante().getApellidos(),
                solicitud.getSolicitante().getVinculo() == null ? null : solicitud.getSolicitante().getVinculo().name(),
                categoria == null ? null : categoria.getId(),
                categoria == null ? null : categoria.getNombre(),
                prioridad == null ? null : prioridad.getId(),
                prioridad == null ? null : prioridad.getNombre(),
                area == null ? null : area.getId(),
                area == null ? null : area.getNombre(),
                asignacion == null ? null : asignacion.getTecnico().getId(),
                asignacion == null ? null
                        : asignacion.getTecnico().getNombres() + " " + asignacion.getTecnico().getApellidos(),
                solicitud.getSolucion(),
                Tiempo.aLima(limiteRevision),
                Tiempo.aLima(limiteResolucion),
                plazoIncumplido,
                solicitud.getTipoCierre() == null ? null : solicitud.getTipoCierre().name(),
                principal == null ? null : principal.getId(),
                principal == null ? null : principal.getCodigo(),
                calificacion == null ? null : CalificacionItemResponse.from(calificacion),
                reaperturaPendiente,
                reaperturaId,
                Tiempo.aLima(solicitud.getResueltaEn()),
                Tiempo.aLima(solicitud.getCerradaEn()),
                Tiempo.aLima(solicitud.getCreadoEn()),
                Tiempo.aLima(solicitud.getActualizadoEn()));
    }

    public Integer getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getEstado() {
        return estado;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public Integer getSolicitanteId() {
        return solicitanteId;
    }

    public String getSolicitanteNombre() {
        return solicitanteNombre;
    }

    public String getVinculoSolicitante() {
        return vinculoSolicitante;
    }

    public Integer getCategoriaId() {
        return categoriaId;
    }

    public String getCategoriaNombre() {
        return categoriaNombre;
    }

    public Integer getPrioridadId() {
        return prioridadId;
    }

    public String getPrioridadNombre() {
        return prioridadNombre;
    }

    public Integer getAreaId() {
        return areaId;
    }

    public String getAreaNombre() {
        return areaNombre;
    }

    public Integer getResponsableId() {
        return responsableId;
    }

    public String getResponsableNombre() {
        return responsableNombre;
    }

    public String getSolucion() {
        return solucion;
    }

    public OffsetDateTime getLimiteRevision() {
        return limiteRevision;
    }

    public OffsetDateTime getLimiteResolucion() {
        return limiteResolucion;
    }

    public Boolean getPlazoIncumplido() {
        return plazoIncumplido;
    }

    public String getTipoCierre() {
        return tipoCierre;
    }

    public Integer getSolicitudPrincipalId() {
        return solicitudPrincipalId;
    }

    public String getSolicitudPrincipalCodigo() {
        return solicitudPrincipalCodigo;
    }

    public CalificacionItemResponse getCalificacion() {
        return calificacion;
    }

    public Boolean getReaperturaPendiente() {
        return reaperturaPendiente;
    }

    public Integer getReaperturaId() {
        return reaperturaId;
    }

    public OffsetDateTime getResueltaEn() {
        return resueltaEn;
    }

    public OffsetDateTime getCerradaEn() {
        return cerradaEn;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public OffsetDateTime getActualizadoEn() {
        return actualizadoEn;
    }
}
