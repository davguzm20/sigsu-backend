package com.sigsu.backend.observability.metrics;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.notificaciones.repositories.NotificacionRepository;
import com.sigsu.backend.observability.scheduler.SchedulerRunTracker;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SigsuMetricsTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private AsignacionRepository asignacionRepository;

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SlaService slaService;

    private SimpleMeterRegistry registry;
    private SchedulerRunTracker runTracker;
    private SigsuMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        runTracker = new SchedulerRunTracker();
        metrics = new SigsuMetrics(registry, solicitudRepository, asignacionRepository, notificacionRepository,
                usuarioRepository, slaService, runTracker);
    }

    @Test
    @DisplayName("UT-OBS-11 publica las métricas de negocio sin consultar la base en cada scrape")
    void refreshesBusinessGauges() {
        SolicitudEntity vencida = solicitud(1);
        SolicitudEntity sinAsignar = solicitud(2);
        AsignacionEntity asignacion = new AsignacionEntity();
        asignacion.setSolicitud(vencida);

        when(solicitudRepository.countByEstado(any())).thenReturn(1L);
        when(solicitudRepository.findByEstadoInOrderByCreadoEnAsc(any())).thenReturn(List.of(vencida, sinAsignar));
        when(slaService.vencida(vencida)).thenReturn(true);
        when(slaService.vencida(sinAsignar)).thenReturn(false);
        when(asignacionRepository.findBySolicitudIdInAndFinalizadaEnIsNull(anyList()))
                .thenReturn(List.of(asignacion));
        when(notificacionRepository.countByLeidaFalse()).thenReturn(4L);
        when(usuarioRepository.countByActivoTrue()).thenReturn(7L);

        metrics.refresh();

        assertThat(gauge(SigsuMetrics.OPEN_REQUESTS)).isEqualTo(2);
        assertThat(gauge(SigsuMetrics.OVERDUE_REQUESTS)).isEqualTo(1);
        assertThat(gauge(SigsuMetrics.UNASSIGNED_REQUESTS)).isEqualTo(1);
        assertThat(gauge(SigsuMetrics.UNREAD_NOTIFICATIONS)).isEqualTo(4);
        assertThat(gauge(SigsuMetrics.ACTIVE_USERS)).isEqualTo(7);
        assertThat(gauge(SigsuMetrics.METRICS_LAST_REFRESH)).isPositive();
        assertThat(registry.get(SigsuMetrics.REQUESTS_BY_STATE)
                .tag("state", EstadoSolicitudEnum.REGISTRADA.name())
                .gauge()
                .value()).isEqualTo(1);
    }

    @Test
    @DisplayName("UT-OBS-12 refleja el estado del planificador en gauges")
    void exposesSchedulerState() {
        runTracker.recordSuccess(125);

        assertThat(gauge(SigsuMetrics.SCHEDULER_LAST_RUN)).isPositive();
        assertThat(gauge(SigsuMetrics.SCHEDULER_LAST_SUCCESS)).isPositive();
        assertThat(gauge(SigsuMetrics.SCHEDULER_FAILURES)).isZero();
    }

    private double gauge(String name) {
        return registry.get(name).gauge().value();
    }

    private SolicitudEntity solicitud(int id) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", id);
        return solicitud;
    }
}
