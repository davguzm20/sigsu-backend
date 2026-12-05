package com.sigsu.backend.notificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.calificaciones.repositories.RevisionRepository;
import com.sigsu.backend.notificaciones.entities.TipoEventoEnum;
import com.sigsu.backend.observability.scheduler.SchedulerRunTracker;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionSchedulerObservabilityTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RevisionRepository revisionRepository;

    @Mock
    private SlaService slaService;

    @Mock
    private NotificacionService notificacionService;

    private SchedulerRunTracker tracker;
    private NotificacionScheduler scheduler;

    @BeforeEach
    void setUp() {
        tracker = new SchedulerRunTracker();
        scheduler = new NotificacionScheduler(solicitudRepository, revisionRepository, usuarioRepository,
                slaService, notificacionService, tracker);
    }

    @Test
    @DisplayName("UT-OBS-18 notifica vencimientos y registra el éxito de la tarea")
    void notifiesOverdueRequestsAndTracksSuccess() {
        SolicitudEntity solicitud = solicitud();
        UsuarioEntity supervisor = supervisor();
        when(solicitudRepository.findByEstadoInOrderByCreadoEnAsc(any())).thenReturn(List.of(solicitud));
        when(revisionRepository.findByCerradaEnIsNullAndVenceEnLessThanEqualOrderByVenceEnAsc(any()))
                .thenReturn(List.of());
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisor));
        when(slaService.vencida(solicitud)).thenReturn(true);

        scheduler.revisarVencimientos();

        verify(notificacionService).crearSiNoExiste(1, 7, TipoEventoEnum.VENCIMIENTO, "REGISTRADA-7");
        assertThat(tracker.hasRun()).isTrue();
        assertThat(tracker.wasLastRunSuccessful()).isTrue();
        assertThat(tracker.getConsecutiveFailures()).isZero();
    }

    @Test
    @DisplayName("UT-OBS-19 registra el fallo cuando la consulta de vencimientos falla")
    void tracksFailure() {
        when(solicitudRepository.findByEstadoInOrderByCreadoEnAsc(any()))
                .thenThrow(new IllegalStateException("base no disponible"));

        assertThatThrownBy(() -> scheduler.revisarVencimientos())
                .isInstanceOf(IllegalStateException.class);

        assertThat(tracker.hasRun()).isTrue();
        assertThat(tracker.wasLastRunSuccessful()).isFalse();
        assertThat(tracker.getConsecutiveFailures()).isEqualTo(1);
        verify(notificacionService, never()).crearSiNoExiste(any(), any(), any(), any());
    }

    private SolicitudEntity solicitud() {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        solicitud.setEstado(EstadoSolicitudEnum.REGISTRADA);
        return solicitud;
    }

    private UsuarioEntity supervisor() {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", 7);
        user.setRol(RolEnum.SUPERVISOR);
        return user;
    }
}
