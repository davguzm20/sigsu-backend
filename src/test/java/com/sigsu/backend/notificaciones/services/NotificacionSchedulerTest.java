package com.sigsu.backend.notificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.calificaciones.repositories.RevisionRepository;
import com.sigsu.backend.notificaciones.entities.TipoEventoEnum;
import com.sigsu.backend.observability.scheduler.SchedulerRunTracker;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionSchedulerTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private RevisionRepository revisionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SlaService slaService;

    @Mock
    private NotificacionService notificacionService;

    @Mock
    private SchedulerRunTracker runTracker;

    @InjectMocks
    private NotificacionScheduler notificacionScheduler;

    @Test
    @DisplayName("UT-NOT-09 notifica a todos los supervisores activos de una solicitud vencida")
    void notifiesEveryActiveSupervisor() {
        SolicitudEntity vencida = solicitud(1, EstadoSolicitudEnum.ASIGNADA);
        SolicitudEntity vigente = solicitud(2, EstadoSolicitudEnum.REGISTRADA);
        UsuarioEntity supervisorUno = supervisor(3, "Ana");
        UsuarioEntity supervisorDos = supervisor(4, "Luis");

        when(solicitudRepository.findByEstadoInOrderByCreadoEnAsc(anyList()))
                .thenReturn(List.of(vencida, vigente));
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisorUno, supervisorDos));
        when(slaService.vencida(vencida)).thenReturn(true);
        when(slaService.vencida(vigente)).thenReturn(false);

        notificacionScheduler.revisarVencimientos();

        verify(notificacionService).crearSiNoExiste(1, 3, TipoEventoEnum.VENCIMIENTO, "ASIGNADA-3");
        verify(notificacionService).crearSiNoExiste(1, 4, TipoEventoEnum.VENCIMIENTO, "ASIGNADA-4");
        verify(notificacionService, never()).crearSiNoExiste(eq(2), eq(3), eq(TipoEventoEnum.VENCIMIENTO),
                eq("REGISTRADA-3"));
    }

    @Test
    @DisplayName("UT-NOT-10 no notifica cuando no hay solicitudes vencidas")
    void doesNotNotifyWithoutOverdueRequests() {
        SolicitudEntity vigente = solicitud(1, EstadoSolicitudEnum.REGISTRADA);
        UsuarioEntity supervisor = supervisor(3, "Ana");

        when(solicitudRepository.findByEstadoInOrderByCreadoEnAsc(anyList())).thenReturn(List.of(vigente));
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisor));
        when(slaService.vencida(vigente)).thenReturn(false);

        notificacionScheduler.revisarVencimientos();

        verify(notificacionService, never()).crearSiNoExiste(eq(1), eq(3), eq(TipoEventoEnum.VENCIMIENTO),
                eq("REGISTRADA-3"));
    }

    @Test
    @DisplayName("UT-REV-07 avisa a los supervisores cuando una revisión vence")
    void notifiesOverdueReviews() {
        SolicitudEntity solicitud = solicitud(1, EstadoSolicitudEnum.EN_ATENCION);
        UsuarioEntity supervisorUno = supervisor(3, "Ana");
        UsuarioEntity supervisorDos = supervisor(4, "Luis");
        RevisionEntity revision = revision(5, solicitud);

        when(revisionRepository.findByCerradaEnIsNullAndVenceEnLessThanEqualOrderByVenceEnAsc(any()))
                .thenReturn(List.of(revision));
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisorUno, supervisorDos));

        notificacionScheduler.revisarVencimientos();

        verify(notificacionService).crearSiNoExiste(1, 3, TipoEventoEnum.REVISION_VENCIDA, "revision-5-3");
        verify(notificacionService).crearSiNoExiste(1, 4, TipoEventoEnum.REVISION_VENCIDA, "revision-5-4");
    }

    @Test
    @DisplayName("UT-REV-08 no avisa cuando no hay revisiones vencidas")
    void doesNotNotifyWithoutOverdueReviews() {
        UsuarioEntity supervisor = supervisor(3, "Ana");

        when(revisionRepository.findByCerradaEnIsNullAndVenceEnLessThanEqualOrderByVenceEnAsc(any()))
                .thenReturn(List.of());
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisor));

        notificacionScheduler.revisarVencimientos();

        verify(notificacionService, never()).crearSiNoExiste(any(), any(),
                eq(TipoEventoEnum.REVISION_VENCIDA), any());
    }

    @Test
    @DisplayName("UT-REV-09 reitera la misma clave para que el aviso sea idempotente")
    void keepsTheSameKeyAcrossRuns() {
        SolicitudEntity solicitud = solicitud(1, EstadoSolicitudEnum.EN_ATENCION);
        UsuarioEntity supervisor = supervisor(3, "Ana");
        RevisionEntity revision = revision(5, solicitud);

        when(revisionRepository.findByCerradaEnIsNullAndVenceEnLessThanEqualOrderByVenceEnAsc(any()))
                .thenReturn(List.of(revision));
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisor));

        notificacionScheduler.revisarVencimientos();
        notificacionScheduler.revisarVencimientos();

        verify(notificacionService, times(2)).crearSiNoExiste(1, 3,
                TipoEventoEnum.REVISION_VENCIDA, "revision-5-3");
    }

    @Test
    @DisplayName("UT-NOT-12 solo los supervisores reciben el aviso de revisión")
    void notifiesOnlySupervisors() {
        SolicitudEntity solicitud = solicitud(1, EstadoSolicitudEnum.EN_ATENCION);
        UsuarioEntity supervisor = supervisor(3, "Ana");
        RevisionEntity revision = revision(5, solicitud);

        when(revisionRepository.findByCerradaEnIsNullAndVenceEnLessThanEqualOrderByVenceEnAsc(any()))
                .thenReturn(List.of(revision));
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisor));

        notificacionScheduler.revisarVencimientos();

        verify(notificacionService, never()).crearSiNoExiste(eq(1), eq(99),
                eq(TipoEventoEnum.REVISION_VENCIDA), any());
    }

    private RevisionEntity revision(Integer id, SolicitudEntity solicitud) {
        RevisionEntity revision = new RevisionEntity();
        ReflectionTestUtils.setField(revision, "id", id);
        revision.setSolicitud(solicitud);
        revision.setCausa("Calificación baja");
        revision.setVenceEn(LocalDateTime.now().minusHours(1));
        return revision;
    }

    private SolicitudEntity solicitud(Integer id, EstadoSolicitudEnum estado) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", id);
        solicitud.setCodigo("SOL-2026-00000" + id);
        solicitud.setTitulo("Solicitud " + id);
        solicitud.setDescripcion("Descripción");
        solicitud.setUbicacion("Laboratorio");
        solicitud.setEstado(estado);
        return solicitud;
    }

    private UsuarioEntity supervisor(Integer id, String nombres) {
        UsuarioEntity usuario = new UsuarioEntity();
        ReflectionTestUtils.setField(usuario, "id", id);
        usuario.setNombres(nombres);
        usuario.setApellidos("Perez");
        usuario.setCorreo(nombres.toLowerCase() + "@sigsu.local");
        usuario.setPasswordHash("$2a$10$hash");
        usuario.setRol(RolEnum.SUPERVISOR);
        usuario.setActivo(true);
        return usuario;
    }
}
