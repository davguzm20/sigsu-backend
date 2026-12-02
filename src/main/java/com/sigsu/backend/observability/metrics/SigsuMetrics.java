package com.sigsu.backend.observability.metrics;

import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.notificaciones.repositories.NotificacionRepository;
import com.sigsu.backend.observability.scheduler.SchedulerRunTracker;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Métricas de negocio que no puede deducir Micrometer por sí solo.
 *
 * <p>Se calculan periódicamente y se publican como gauges para que Prometheus no
 * ejecute consultas costosas en cada scrape. Los contadores de eventos se actualizan
 * desde {@link BusinessMetricsAspect}.</p>
 */
@Component
public class SigsuMetrics {

    public static final String OPEN_REQUESTS = "sigsu.solicitudes.open";
    public static final String OVERDUE_REQUESTS = "sigsu.sla.overdue";
    public static final String UNASSIGNED_REQUESTS = "sigsu.solicitudes.unassigned";
    public static final String UNREAD_NOTIFICATIONS = "sigsu.notificaciones.unread";
    public static final String ACTIVE_USERS = "sigsu.users.active";
    public static final String REQUESTS_BY_STATE = "sigsu.solicitudes.by.state";
    public static final String SCHEDULER_LAST_RUN = "sigsu.notifications.scheduler.last.run.epoch";
    public static final String SCHEDULER_LAST_SUCCESS = "sigsu.notifications.scheduler.last.success.epoch";
    public static final String SCHEDULER_FAILURES = "sigsu.notifications.scheduler.consecutive.failures";
    public static final String METRICS_LAST_REFRESH = "sigsu.observability.metrics.last.refresh.epoch";

    private static final Set<EstadoSolicitudEnum> OPEN_STATES = EnumSet.of(
            EstadoSolicitudEnum.REGISTRADA,
            EstadoSolicitudEnum.EN_EVALUACION,
            EstadoSolicitudEnum.ASIGNADA,
            EstadoSolicitudEnum.EN_ATENCION,
            EstadoSolicitudEnum.RESUELTA);

    private final SolicitudRepository solicitudRepository;
    private final AsignacionRepository asignacionRepository;
    private final NotificacionRepository notificacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final SlaService slaService;
    private final SchedulerRunTracker schedulerRunTracker;

    private final AtomicLong open = new AtomicLong();
    private final AtomicLong overdue = new AtomicLong();
    private final AtomicLong unassigned = new AtomicLong();
    private final AtomicLong unread = new AtomicLong();
    private final AtomicLong activeUsers = new AtomicLong();
    private final AtomicLong lastRefresh = new AtomicLong();
    private final Map<EstadoSolicitudEnum, AtomicLong> byState = new EnumMap<>(EstadoSolicitudEnum.class);

    public SigsuMetrics(MeterRegistry meterRegistry,
                        SolicitudRepository solicitudRepository,
                        AsignacionRepository asignacionRepository,
                        NotificacionRepository notificacionRepository,
                        UsuarioRepository usuarioRepository,
                        SlaService slaService,
                        SchedulerRunTracker schedulerRunTracker) {
        this.solicitudRepository = solicitudRepository;
        this.asignacionRepository = asignacionRepository;
        this.notificacionRepository = notificacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.slaService = slaService;
        this.schedulerRunTracker = schedulerRunTracker;

        registerGauge(meterRegistry, OPEN_REQUESTS, open,
                "Solicitudes que todavía no están cerradas");
        registerGauge(meterRegistry, OVERDUE_REQUESTS, overdue,
                "Solicitudes abiertas cuyo plazo de estado o resolución ya venció");
        registerGauge(meterRegistry, UNASSIGNED_REQUESTS, unassigned,
                "Solicitudes abiertas sin una asignación activa");
        registerGauge(meterRegistry, UNREAD_NOTIFICATIONS, unread,
                "Notificaciones internas pendientes de lectura");
        registerGauge(meterRegistry, ACTIVE_USERS, activeUsers,
                "Usuarios activos en el sistema");
        registerGauge(meterRegistry, METRICS_LAST_REFRESH, lastRefresh,
                "Última actualización de las métricas de negocio, en epoch seconds");

        for (EstadoSolicitudEnum estado : EstadoSolicitudEnum.values()) {
            AtomicLong value = new AtomicLong();
            byState.put(estado, value);
            Gauge.builder(REQUESTS_BY_STATE, value, AtomicLong::doubleValue)
                    .description("Solicitudes agrupadas por estado")
                    .tag("state", estado.name())
                    .register(meterRegistry);
        }

        Gauge.builder(SCHEDULER_LAST_RUN, schedulerRunTracker, tracker -> tracker.getLastRunEpochSeconds())
                .description("Última ejecución del barrido de vencimientos, en epoch seconds")
                .register(meterRegistry);
        Gauge.builder(SCHEDULER_LAST_SUCCESS, schedulerRunTracker, tracker -> tracker.getLastSuccessEpochSeconds())
                .description("Última ejecución exitosa del barrido de vencimientos, en epoch seconds")
                .register(meterRegistry);
        Gauge.builder(SCHEDULER_FAILURES, schedulerRunTracker, tracker -> tracker.getConsecutiveFailures())
                .description("Fallos consecutivos del barrido de vencimientos")
                .register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "${sigsu.observability.metrics.refresh-ms:30000}",
            initialDelayString = "${sigsu.observability.metrics.initial-delay-ms:15000}")
    @Transactional(readOnly = true)
    public void refresh() {
        for (EstadoSolicitudEnum estado : EstadoSolicitudEnum.values()) {
            byState.get(estado).set(solicitudRepository.countByEstado(estado));
        }

        List<SolicitudEntity> abiertas = solicitudRepository.findByEstadoInOrderByCreadoEnAsc(OPEN_STATES);
        open.set(abiertas.size());
        overdue.set(abiertas.stream().filter(slaService::vencida).count());

        Set<Integer> asignadas = asignacionRepository
                .findBySolicitudIdInAndFinalizadaEnIsNull(abiertas.stream().map(SolicitudEntity::getId).toList())
                .stream()
                .map(asignacion -> asignacion.getSolicitud().getId())
                .collect(java.util.stream.Collectors.toSet());
        unassigned.set(abiertas.stream()
                .filter(solicitud -> !asignadas.contains(solicitud.getId()))
                .count());

        unread.set(notificacionRepository.countByLeidaFalse());
        activeUsers.set(usuarioRepository.countByActivoTrue());
        lastRefresh.set(Instant.now().getEpochSecond());
    }

    private void registerGauge(MeterRegistry registry, String name, AtomicLong value, String description) {
        Gauge.builder(name, value, AtomicLong::doubleValue)
                .description(description)
                .register(registry);
    }
}
