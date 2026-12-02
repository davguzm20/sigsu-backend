package com.sigsu.backend.notificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.calificaciones.repositories.RevisionRepository;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.entities.TipoEventoEnum;
import com.sigsu.backend.observability.scheduler.SchedulerRunTracker;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import io.micrometer.observation.annotation.Observed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class NotificacionScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificacionScheduler.class);

    private final SolicitudRepository solicitudRepository;
    private final RevisionRepository revisionRepository;
    private final UsuarioRepository usuarioRepository;
    private final SlaService slaService;
    private final NotificacionService notificacionService;
    private final SchedulerRunTracker runTracker;

    public NotificacionScheduler(SolicitudRepository solicitudRepository, RevisionRepository revisionRepository,
                                 UsuarioRepository usuarioRepository, SlaService slaService,
                                 NotificacionService notificacionService, SchedulerRunTracker runTracker) {
        this.solicitudRepository = solicitudRepository;
        this.revisionRepository = revisionRepository;
        this.usuarioRepository = usuarioRepository;
        this.slaService = slaService;
        this.notificacionService = notificacionService;
        this.runTracker = runTracker;
    }

    @Scheduled(fixedDelayString = "${sigsu.notificaciones.intervalo-ms:300000}",
            initialDelayString = "${sigsu.notificaciones.retraso-inicial-ms:60000}")
    @Transactional
    @Observed(name = "sigsu.notificaciones.scheduler", contextualName = "barrer-vencimientos")
    public void revisarVencimientos() {
        long start = System.nanoTime();
        try {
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

            long durationMs = (System.nanoTime() - start) / 1_000_000;
            runTracker.recordSuccess(durationMs);
            LOGGER.atInfo()
                    .addKeyValue("openRequests", abiertas.size())
                    .addKeyValue("supervisors", supervisores.size())
                    .addKeyValue("overdueReviews", revisionesVencidas.size())
                    .addKeyValue("durationMs", durationMs)
                    .log("Barrido de vencimientos completado");
        } catch (RuntimeException ex) {
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            runTracker.recordFailure(durationMs);
            LOGGER.atError()
                    .addKeyValue("durationMs", durationMs)
                    .setCause(ex)
                    .log("Falló el barrido de vencimientos");
            throw ex;
        }
    }
}
