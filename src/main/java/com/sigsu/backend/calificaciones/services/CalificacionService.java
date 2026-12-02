package com.sigsu.backend.calificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.dtos.CalificacionRequest;
import com.sigsu.backend.calificaciones.dtos.CalificacionResponse;
import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.calificaciones.repositories.CalificacionRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ConflictException;
import com.sigsu.backend.common.exceptions.ForbiddenException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import io.micrometer.observation.annotation.Observed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CalificacionService {

    private static final long HORAS_VENTANA = 168;
    private static final String SOLICITUD_NOT_FOUND = "Solicitud no encontrada";
    private static final String FORBIDDEN = "La solicitud no pertenece al solicitante autenticado";
    private static final String NOT_RATEABLE = "La solicitud no está en un estado calificable";
    private static final String DUPLICATED = "Las solicitudes duplicadas no se pueden calificar";
    private static final String ALREADY_RATED = "La solicitud ya tiene una calificación y debe usar la edición";
    private static final String NOT_RATED = "La solicitud no tiene calificación";
    private static final String OUT_OF_WINDOW = "El plazo de 168 horas para calificar ya venció";
    private static final String NO_RESOLUTION = "La solicitud no tiene una fecha de resolución";

    private final CalificacionRepository calificacionRepository;
    private final SolicitudRepository solicitudRepository;
    private final RevisionService revisionService;
    private final NotificacionService notificacionService;
    private final Clock clock;

    public CalificacionService(CalificacionRepository calificacionRepository, SolicitudRepository solicitudRepository,
                               RevisionService revisionService, NotificacionService notificacionService, Clock clock) {
        this.calificacionRepository = calificacionRepository;
        this.solicitudRepository = solicitudRepository;
        this.revisionService = revisionService;
        this.notificacionService = notificacionService;
        this.clock = clock;
    }

    @Transactional
    @Observed(name = "sigsu.calificaciones.register", contextualName = "registrar-calificacion")
    public CalificacionResponse registrar(Integer solicitudId, CalificacionRequest request, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkOwner(solicitud, user);
        checkRateable(solicitud);
        checkWindow(solicitud);

        if (calificacionRepository.existsBySolicitudId(solicitudId)) {
            throw new ConflictException(ALREADY_RATED);
        }

        return guardar(solicitud, request);
    }

    @Transactional
    public CalificacionResponse editar(Integer solicitudId, CalificacionRequest request, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkOwner(solicitud, user);
        checkRateable(solicitud);
        checkWindow(solicitud);

        if (!calificacionRepository.existsBySolicitudId(solicitudId)) {
            throw new ResourceNotFoundException(NOT_RATED);
        }

        return guardar(solicitud, request);
    }

    @Transactional(readOnly = true)
    public CalificacionResponse consultar(Integer solicitudId, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkReadAccess(solicitud, user);

        List<CalificacionEntity> calificaciones = calificacionRepository
                .findBySolicitudIdOrderByCreadoEnAscIdAsc(solicitudId);
        if (calificaciones.isEmpty()) {
            throw new ResourceNotFoundException(NOT_RATED);
        }

        return CalificacionResponse.from(solicitudId, calificaciones);
    }

    @Transactional(readOnly = true)
    public CalificacionEntity vigente(Integer solicitudId) {
        return calificacionRepository.findFirstBySolicitudIdOrderByCreadoEnDescIdDesc(solicitudId).orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<Integer, CalificacionEntity> vigentes(List<Integer> solicitudIds) {
        if (solicitudIds.isEmpty()) {
            return Map.of();
        }

        Map<Integer, CalificacionEntity> vigentes = new HashMap<>();
        for (CalificacionEntity calificacion : calificacionRepository
                .findBySolicitudIdInOrderByCreadoEnAscIdAsc(solicitudIds)) {
            vigentes.put(calificacion.getSolicitud().getId(), calificacion);
        }

        return vigentes;
    }

    private CalificacionResponse guardar(SolicitudEntity solicitud, CalificacionRequest request) {
        CalificacionEntity calificacion = new CalificacionEntity();
        calificacion.setSolicitud(solicitud);
        calificacion.setNota(request.getNota().byteValue());
        calificacion.setComentario(request.getComentario());
        calificacionRepository.save(calificacion);

        if (request.getNota() <= 2) {
            RevisionEntity revision = revisionService.registrarPorNotaBaja(solicitud, request.getNota());
            notificacionService.notificarRevision(solicitud, revision.getId());
        }

        return CalificacionResponse.from(solicitud.getId(),
                calificacionRepository.findBySolicitudIdOrderByCreadoEnAscIdAsc(solicitud.getId()));
    }

    private void checkOwner(SolicitudEntity solicitud, UsuarioEntity user) {
        if (!solicitud.getSolicitante().getId().equals(user.getId())) {
            throw new ForbiddenException(FORBIDDEN);
        }
    }

    private void checkReadAccess(SolicitudEntity solicitud, UsuarioEntity user) {
        if (user.getRol() == RolEnum.SOLICITANTE) {
            checkOwner(solicitud, user);
            return;
        }
        if (user.getRol() == RolEnum.TECNICO) {
            throw new ForbiddenException("El técnico no puede consultar la calificación");
        }
    }

    private void checkRateable(SolicitudEntity solicitud) {
        if (solicitud.getTipoCierre() == TipoCierreEnum.DUPLICADA) {
            throw new BusinessRuleException(DUPLICATED);
        }
        boolean resuelta = solicitud.getEstado() == EstadoSolicitudEnum.RESUELTA;
        boolean cerradaPorResolucion = solicitud.getEstado() == EstadoSolicitudEnum.CERRADA
                && solicitud.getTipoCierre() == TipoCierreEnum.RESUELTA;
        if (!resuelta && !cerradaPorResolucion) {
            throw new BusinessRuleException(NOT_RATEABLE);
        }
    }

    private void checkWindow(SolicitudEntity solicitud) {
        LocalDateTime referencia = solicitud.getCerradaEn() != null
                ? solicitud.getCerradaEn()
                : solicitud.getResueltaEn();
        if (referencia == null) {
            throw new BusinessRuleException(NO_RESOLUTION);
        }
        if (LocalDateTime.now(clock).isAfter(referencia.plusHours(HORAS_VENTANA))) {
            throw new BusinessRuleException(OUT_OF_WINDOW);
        }
    }
}
