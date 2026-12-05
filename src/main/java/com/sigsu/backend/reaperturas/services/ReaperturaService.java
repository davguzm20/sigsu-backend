package com.sigsu.backend.reaperturas.services;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ConflictException;
import com.sigsu.backend.common.exceptions.ForbiddenException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.reaperturas.dtos.DecisionReaperturaEnum;
import com.sigsu.backend.reaperturas.dtos.DecisionReaperturaRequest;
import com.sigsu.backend.reaperturas.dtos.ReaperturaResponse;
import com.sigsu.backend.reaperturas.entities.EstadoReaperturaEnum;
import com.sigsu.backend.reaperturas.entities.ReaperturaEntity;
import com.sigsu.backend.reaperturas.repositories.ReaperturaRepository;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import io.micrometer.observation.annotation.Observed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReaperturaService {

    private static final String SOLICITUD_NOT_FOUND = "Solicitud no encontrada";
    private static final String REAPERTURA_NOT_FOUND = "Reapertura no encontrada";
    private static final String FORBIDDEN = "La solicitud no pertenece al solicitante autenticado";
    private static final String INVALID_STATE = "Solo se puede pedir la reapertura de una solicitud resuelta";
    private static final String ALREADY_PENDING = "La solicitud ya tiene una reapertura pendiente";
    private static final String ALREADY_DECIDED = "La reapertura ya fue decidida";
    private static final String NO_LONGER_RESOLVED = "La solicitud ya no está resuelta";
    private static final String DECISION_WINDOW_EXPIRED = "El plazo para decidir la reapertura ya venció";

    private final ReaperturaRepository reaperturaRepository;
    private final SolicitudRepository solicitudRepository;
    private final AsignacionRepository asignacionRepository;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final NotificacionService notificacionService;
    private final SlaService slaService;

    public ReaperturaService(ReaperturaRepository reaperturaRepository, SolicitudRepository solicitudRepository,
                             AsignacionRepository asignacionRepository,
                             HistorialEstadoRepository historialEstadoRepository,
                             NotificacionService notificacionService, SlaService slaService) {
        this.reaperturaRepository = reaperturaRepository;
        this.solicitudRepository = solicitudRepository;
        this.asignacionRepository = asignacionRepository;
        this.historialEstadoRepository = historialEstadoRepository;
        this.notificacionService = notificacionService;
        this.slaService = slaService;
    }

    @Transactional
    @Observed(name = "sigsu.reaperturas.request", contextualName = "solicitar-reapertura")
    public ReaperturaResponse solicitar(Integer solicitudId, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));

        if (!solicitud.getSolicitante().getId().equals(user.getId())) {
            throw new ForbiddenException(FORBIDDEN);
        }
        if (solicitud.getEstado() != EstadoSolicitudEnum.RESUELTA) {
            throw new BusinessRuleException(INVALID_STATE);
        }
        if (reaperturaRepository.existsBySolicitudIdAndEstado(solicitudId, EstadoReaperturaEnum.PENDIENTE)) {
            throw new ConflictException(ALREADY_PENDING);
        }

        ReaperturaEntity reapertura = new ReaperturaEntity();
        reapertura.setSolicitud(solicitud);
        reapertura.setEstado(EstadoReaperturaEnum.PENDIENTE);
        reapertura.setSolicitadaEn(Tiempo.ahoraUtc());
        reaperturaRepository.save(reapertura);

        notificacionService.notificarReaperturaSolicitada(solicitud, reapertura.getId());

        return ReaperturaResponse.from(reapertura);
    }

    @Transactional
    @Observed(name = "sigsu.reaperturas.decide", contextualName = "decidir-reapertura")
    public ReaperturaResponse decidir(Integer solicitudId, Integer reaperturaId, DecisionReaperturaRequest request,
                                      UsuarioEntity supervisor) {
        SolicitudEntity solicitud = solicitudRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        ReaperturaEntity reapertura = reaperturaRepository.findByIdAndSolicitudId(reaperturaId, solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(REAPERTURA_NOT_FOUND));

        if (reapertura.getEstado() != EstadoReaperturaEnum.PENDIENTE) {
            throw new BusinessRuleException(ALREADY_DECIDED);
        }
        if (solicitud.getEstado() != EstadoSolicitudEnum.RESUELTA) {
            throw new BusinessRuleException(NO_LONGER_RESOLVED);
        }
        if (slaService.vencida(solicitud)) {
            throw new BusinessRuleException(DECISION_WINDOW_EXPIRED);
        }

        reapertura.setSupervisor(supervisor);
        reapertura.setDecididaEn(Tiempo.ahoraUtc());
        reapertura.setMotivoDecision(request.getMotivo());

        if (request.getDecision() == DecisionReaperturaEnum.APROBAR) {
            aprobar(solicitud, reapertura, supervisor);
        } else {
            reapertura.setEstado(EstadoReaperturaEnum.RECHAZADA);
        }

        notificacionService.notificarDecisionReapertura(solicitud, reapertura.getId());

        return ReaperturaResponse.from(reapertura);
    }

    @Transactional(readOnly = true)
    public boolean hayPendiente(Integer solicitudId) {
        return reaperturaRepository.existsBySolicitudIdAndEstado(solicitudId, EstadoReaperturaEnum.PENDIENTE);
    }

    @Transactional(readOnly = true)
    public Integer pendienteId(Integer solicitudId) {
        return reaperturaRepository
                .findFirstBySolicitudIdAndEstadoOrderBySolicitadaEnDesc(solicitudId, EstadoReaperturaEnum.PENDIENTE)
                .map(ReaperturaEntity::getId)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<Integer, Integer> pendientes(List<Integer> solicitudIds) {
        if (solicitudIds.isEmpty()) {
            return Map.of();
        }

        Map<Integer, Integer> pendientes = new HashMap<>();
        for (ReaperturaEntity reapertura : reaperturaRepository
                .findBySolicitudIdInAndEstadoOrderBySolicitadaEnDesc(solicitudIds, EstadoReaperturaEnum.PENDIENTE)) {
            pendientes.putIfAbsent(reapertura.getSolicitud().getId(), reapertura.getId());
        }

        return pendientes;
    }

    private void aprobar(SolicitudEntity solicitud, ReaperturaEntity reapertura, UsuarioEntity supervisor) {
        AsignacionEntity asignacion = asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(solicitud.getId())
                .orElse(null);

        reapertura.setEstado(EstadoReaperturaEnum.APROBADA);
        reapertura.setSolucionAnterior(solicitud.getSolucion());
        reapertura.setTecnicoAnterior(asignacion == null ? null : asignacion.getTecnico());

        solicitud.setEstado(EstadoSolicitudEnum.EN_ATENCION);
        solicitud.setResueltaEn(null);
        solicitud.setSolucion(null);

        HistorialEstadoEntity historial = new HistorialEstadoEntity();
        historial.setSolicitud(solicitud);
        historial.setEstadoOrigen(EstadoSolicitudEnum.RESUELTA);
        historial.setEstadoDestino(EstadoSolicitudEnum.EN_ATENCION);
        historial.setActor(supervisor);
        historial.setCambiadoEn(Tiempo.ahoraUtc());
        historial.setObservacion(reapertura.getMotivoDecision());
        historialEstadoRepository.save(historial);
    }
}
