package com.sigsu.backend.asignaciones.services;

import com.sigsu.backend.asignaciones.dtos.AsignacionResponse;
import com.sigsu.backend.asignaciones.dtos.AsignarTecnicoRequest;
import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import io.micrometer.observation.annotation.Observed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AsignacionService {

    private static final String SOLICITUD_NOT_FOUND = "Solicitud no encontrada";
    private static final String TECNICO_NOT_FOUND = "Técnico no encontrado";
    private static final String NEEDS_CLASSIFICATION = "La solicitud debe tener categoría, prioridad y área antes de asignar un técnico";
    private static final String FIRST_ASSIGNMENT_STATE = "La solicitud debe estar en evaluación para la primera asignación";
    private static final String REASSIGNMENT_STATE = "Solo se puede reasignar una solicitud asignada o en atención";
    private static final String SAME_TECHNICIAN = "La solicitud ya está asignada a ese técnico";
    private static final String NOT_A_TECNICO = "El usuario indicado no tiene el rol de técnico";
    private static final String INACTIVE_TECNICO = "El técnico indicado está desactivado";

    private final SolicitudRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final AsignacionRepository asignacionRepository;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final NotificacionService notificacionService;

    public AsignacionService(SolicitudRepository solicitudRepository, UsuarioRepository usuarioRepository,
                             AsignacionRepository asignacionRepository,
                             HistorialEstadoRepository historialEstadoRepository,
                             NotificacionService notificacionService) {
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
        this.asignacionRepository = asignacionRepository;
        this.historialEstadoRepository = historialEstadoRepository;
        this.notificacionService = notificacionService;
    }

    @Transactional
    @Observed(name = "sigsu.asignaciones.assign", contextualName = "asignar-tecnico")
    public AsignacionResponse asignar(Integer solicitudId, AsignarTecnicoRequest request, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));

        if (solicitud.getCategoria() == null || solicitud.getPrioridad() == null || solicitud.getArea() == null) {
            throw new BusinessRuleException(NEEDS_CLASSIFICATION);
        }

        UsuarioEntity tecnico = usuarioRepository.findById(request.getTecnicoId())
                .orElseThrow(() -> new ResourceNotFoundException(TECNICO_NOT_FOUND));

        if (tecnico.getRol() != RolEnum.TECNICO) {
            throw new BusinessRuleException(NOT_A_TECNICO);
        }
        if (!Boolean.TRUE.equals(tecnico.getActivo())) {
            throw new BusinessRuleException(INACTIVE_TECNICO);
        }

        AsignacionEntity activa = asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(solicitudId)
                .orElse(null);

        if (activa == null) {
            if (solicitud.getEstado() != EstadoSolicitudEnum.EN_EVALUACION) {
                throw new BusinessRuleException(FIRST_ASSIGNMENT_STATE);
            }

            AsignacionEntity asignacion = nuevaAsignacion(solicitud, tecnico, user);
            asignacionRepository.save(asignacion);

            EstadoSolicitudEnum origen = solicitud.getEstado();
            solicitud.setEstado(EstadoSolicitudEnum.ASIGNADA);
            HistorialEstadoEntity historial = new HistorialEstadoEntity();
            historial.setSolicitud(solicitud);
            historial.setEstadoOrigen(origen);
            historial.setEstadoDestino(EstadoSolicitudEnum.ASIGNADA);
            historial.setActor(user);
            historial.setCambiadoEn(Tiempo.ahoraUtc());
            historial.setObservacion("Asignación de técnico");
            historialEstadoRepository.save(historial);
            notificacionService.notificarEstado(solicitud, EstadoSolicitudEnum.ASIGNADA,
                    String.valueOf(historial.getId()));

            return AsignacionResponse.from(asignacion);
        }

        if (solicitud.getEstado() != EstadoSolicitudEnum.ASIGNADA
                && solicitud.getEstado() != EstadoSolicitudEnum.EN_ATENCION) {
            throw new BusinessRuleException(REASSIGNMENT_STATE);
        }
        if (activa.getTecnico().getId().equals(tecnico.getId())) {
            throw new BusinessRuleException(SAME_TECHNICIAN);
        }

        activa.setFinalizadaEn(Tiempo.ahoraUtc());
        AsignacionEntity asignacion = nuevaAsignacion(solicitud, tecnico, user);
        asignacionRepository.save(asignacion);

        return AsignacionResponse.from(asignacion);
    }

    private AsignacionEntity nuevaAsignacion(SolicitudEntity solicitud, UsuarioEntity tecnico, UsuarioEntity supervisor) {
        AsignacionEntity asignacion = new AsignacionEntity();
        asignacion.setSolicitud(solicitud);
        asignacion.setTecnico(tecnico);
        asignacion.setSupervisor(supervisor);
        asignacion.setAsignadaEn(Tiempo.ahoraUtc());
        return asignacion;
    }
}
