package com.sigsu.backend.notificaciones.dtos;

import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.entities.NotificacionEntity;

import java.time.OffsetDateTime;

public class NotificacionResponse {

    private final Integer id;
    private final Integer solicitudId;
    private final String solicitudCodigo;
    private final String tipoEvento;
    private final Boolean leida;
    private final String mensaje;
    private final OffsetDateTime creadoEn;

    public NotificacionResponse(Integer id, Integer solicitudId, String solicitudCodigo, String tipoEvento,
                                Boolean leida, String mensaje, OffsetDateTime creadoEn) {
        this.id = id;
        this.solicitudId = solicitudId;
        this.solicitudCodigo = solicitudCodigo;
        this.tipoEvento = tipoEvento;
        this.leida = leida;
        this.mensaje = mensaje;
        this.creadoEn = creadoEn;
    }

    public static NotificacionResponse from(NotificacionEntity notificacion) {
        return new NotificacionResponse(
                notificacion.getId(),
                notificacion.getSolicitud().getId(),
                notificacion.getSolicitud().getCodigo(),
                notificacion.getTipoEvento().name(),
                notificacion.getLeida(),
                mensaje(notificacion),
                Tiempo.aLima(notificacion.getCreadoEn()));
    }

    private static String mensaje(NotificacionEntity notificacion) {
        String codigo = notificacion.getSolicitud().getCodigo();

        return switch (notificacion.getTipoEvento()) {
            case CAMBIO_ESTADO -> "La solicitud " + codigo + " cambió de estado";
            case RESUELTA -> "La solicitud " + codigo + " fue resuelta";
            case CERRADA -> "La solicitud " + codigo + " fue cerrada";
            case DUPLICADA -> "La solicitud " + codigo + " fue cerrada por duplicidad";
            case REAPERTURA -> "La solicitud " + codigo + " tiene novedades de reapertura";
            case REVISION -> "La solicitud " + codigo + " tiene una calificación baja pendiente de revisión";
            case REVISION_VENCIDA -> "La revisión por calificación baja de la solicitud " + codigo + " venció";
            case VENCIMIENTO -> "La solicitud " + codigo + " superó el plazo de su estado";
        };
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

    public String getTipoEvento() {
        return tipoEvento;
    }

    public Boolean getLeida() {
        return leida;
    }

    public String getMensaje() {
        return mensaje;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }
}
