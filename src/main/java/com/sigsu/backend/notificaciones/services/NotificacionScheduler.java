package com.sigsu.backend.notificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.calificaciones.repositories.RevisionRepository;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.entities.TipoEventoEnum;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class NotificacionScheduler {

    private final SolicitudRepository solicitudRepository;
    private final RevisionRepository revisionRepository;
    private final UsuarioRepository usuarioRepository;
    private final SlaService slaService;
    private final NotificacionService notificacionService;

    public NotificacionScheduler(SolicitudRepository solicitudRepository, RevisionRepository revisionRepository,
                                 UsuarioRepository usuarioRepository, SlaService slaService,
                                 NotificacionService notificacionService) {
        this.solicitudRepository = solicitudRepository;
        this.revisionRepository = revisionRepository;
        this.usuarioRepository = usuarioRepository;
        this.slaService = slaService;
        this.notificacionService = notificacionService;
    }

    @Scheduled(fixedDelayString = "${sigsu.notificaciones.intervalo-ms:300000}",
            initialDelayString = "${sigsu.notificaciones.retraso-inicial-ms:60000}")
    @Transactional
    public void revisarVencimientos() {
        List<SolicitudEntity> abiertas = solicitudRepository.findByEstadoInOrderByCreadoEnAsc(
                List.of(EstadoSolicitudEnum.REGISTRADA, EstadoSolicitudEnum.EN_EVALUACION,
                        EstadoSolicitudEnum.ASIGNADA, EstadoSolicitudEnum.EN_ATENCION,
                        EstadoSolicitudEnum.RESUELTA));
        List<UsuarioEntity> supervisores = usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(
                RolEnum.SUPERVISOR);

        for (SolicitudEntity solicitud : abiertas) {
            if (!slaService.vencida(solicitud)) {
                continue;
            }
            for (UsuarioEntity supervisor : supervisores) {
                notificacionService.crearSiNoExiste(solicitud.getId(), supervisor.getId(),
                        TipoEventoEnum.VENCIMIENTO,
                        solicitud.getEstado().name() + "-" + supervisor.getId());
            }
        }

        List<RevisionEntity> revisionesVencidas = revisionRepository
                .findByCerradaEnIsNullAndVenceEnLessThanEqualOrderByVenceEnAsc(Tiempo.ahoraUtc());

        for (RevisionEntity revision : revisionesVencidas) {
            for (UsuarioEntity supervisor : supervisores) {
                notificacionService.crearSiNoExiste(revision.getSolicitud().getId(), supervisor.getId(),
                        TipoEventoEnum.REVISION_VENCIDA,
                        "revision-" + revision.getId() + "-" + supervisor.getId());
            }
        }
    }
}
