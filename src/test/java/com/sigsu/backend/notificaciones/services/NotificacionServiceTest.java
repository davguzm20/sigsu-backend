package com.sigsu.backend.notificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.common.exceptions.ForbiddenException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.notificaciones.dtos.NotificacionResponse;
import com.sigsu.backend.notificaciones.entities.NotificacionEntity;
import com.sigsu.backend.notificaciones.entities.TipoEventoEnum;
import com.sigsu.backend.notificaciones.repositories.NotificacionRepository;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceTest {

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    private NotificacionService notificacionService;

    @BeforeEach
    void setUp() {
        notificacionService = new NotificacionService(notificacionRepository, usuarioRepository);
    }

    @Test
    @DisplayName("UT-NOT-01 lista solo las notificaciones del usuario autenticado")
    void listsOwnNotifications() {
        UsuarioEntity user = user(1, RolEnum.SOLICITANTE);
        when(notificacionRepository.findByDestinatarioIdOrderByCreadoEnDesc(1))
                .thenReturn(List.of(notificacion(user, TipoEventoEnum.RESUELTA)));

        List<NotificacionResponse> response = notificacionService.listar(user);

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().getMensaje()).contains("fue resuelta");
    }

    @Test
    @DisplayName("UT-NOT-02 marca como leída una notificación propia")
    void marksOwnNotificationAsRead() {
        UsuarioEntity user = user(1, RolEnum.SOLICITANTE);
        NotificacionEntity notificacion = notificacion(user, TipoEventoEnum.CAMBIO_ESTADO);
        when(notificacionRepository.findById(5)).thenReturn(Optional.of(notificacion));

        NotificacionResponse response = notificacionService.marcarLeida(5, user);

        assertThat(response.getLeida()).isTrue();
        assertThat(notificacion.getLeida()).isTrue();
    }

    @Test
    @DisplayName("UT-NOT-03 rechaza marcar una notificación ajena")
    void rejectsForeignNotification() {
        UsuarioEntity owner = user(1, RolEnum.SOLICITANTE);
        when(notificacionRepository.findById(5)).thenReturn(Optional.of(notificacion(owner, TipoEventoEnum.RESUELTA)));

        assertThatThrownBy(() -> notificacionService.marcarLeida(5, user(2, RolEnum.SOLICITANTE)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("La notificación no pertenece al usuario autenticado");
    }

    @Test
    @DisplayName("UT-NOT-04 rechaza una notificación inexistente")
    void rejectsUnknownNotification() {
        when(notificacionRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificacionService.marcarLeida(99, user(1, RolEnum.SOLICITANTE)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Notificación no encontrada");
    }

    @Test
    @DisplayName("UT-NOT-05 el cambio de estado notifica al solicitante")
    void notifiesTheOwnerOnStateChange() {
        SolicitudEntity solicitud = solicitud(user(1, RolEnum.SOLICITANTE));
        when(notificacionRepository.existsByClaveEvento("CAMBIO_ESTADO:1:15")).thenReturn(false);
        when(notificacionRepository.save(any(NotificacionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        notificacionService.notificarEstado(solicitud, EstadoSolicitudEnum.EN_EVALUACION, "15");

        ArgumentCaptor<NotificacionEntity> captor = ArgumentCaptor.forClass(NotificacionEntity.class);
        verify(notificacionRepository).save(captor.capture());
        assertThat(captor.getValue().getEstado()).isEqualTo(EstadoSolicitudEnum.EN_EVALUACION);
    }

    @Test
    @DisplayName("UT-NOT-13 el aviso de cambio de estado incluye el estado nuevo")
    void includesTheNewStateInTheMessage() {
        UsuarioEntity user = user(1, RolEnum.SOLICITANTE);
        NotificacionEntity notificacion = notificacion(user, TipoEventoEnum.CAMBIO_ESTADO);
        notificacion.setEstado(EstadoSolicitudEnum.EN_ATENCION);

        assertThat(NotificacionResponse.from(notificacion).getMensaje())
                .isEqualTo("La solicitud SOL-2026-000001 pasó a En atención");
    }

    @Test
    @DisplayName("UT-NOT-06 no duplica una notificación con la misma clave")
    void doesNotDuplicateAnEvent() {
        SolicitudEntity solicitud = solicitud(user(1, RolEnum.SOLICITANTE));
        when(notificacionRepository.existsByClaveEvento("RESUELTA:1:20")).thenReturn(true);

        notificacionService.notificarEstado(solicitud, EstadoSolicitudEnum.RESUELTA, "20");

        verify(notificacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("UT-NOT-07 la nota baja notifica a todos los supervisores activos")
    void notifiesSupervisorsOnLowRating() {
        SolicitudEntity solicitud = solicitud(user(1, RolEnum.SOLICITANTE));
        UsuarioEntity supervisor = user(3, RolEnum.SUPERVISOR);
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR))
                .thenReturn(List.of(supervisor));
        when(notificacionRepository.existsByClaveEvento(anyString())).thenReturn(false);
        when(notificacionRepository.save(any(NotificacionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        notificacionService.notificarRevision(solicitud, 8);

        verify(notificacionRepository).save(any(NotificacionEntity.class));
    }

    @Test
    @DisplayName("UT-NOT-08 el vencimiento usa la inserción idempotente")
    void insertsOverdueAlertsIdempotently() {
        notificacionService.crearSiNoExiste(1, 3, TipoEventoEnum.VENCIMIENTO, "EN_ATENCION-3");

        verify(notificacionRepository).insertarSiNoExiste(eq(3), eq(1), eq("VENCIMIENTO"),
                eq("VENCIMIENTO:1:EN_ATENCION-3"), any());
    }

    @Test
    @DisplayName("UT-NOT-11 el aviso de revisión vencida identifica la solicitud")
    void describesTheOverdueReviewNotice() {
        UsuarioEntity supervisor = user(3, RolEnum.SUPERVISOR);
        when(notificacionRepository.findByDestinatarioIdOrderByCreadoEnDesc(3))
                .thenReturn(List.of(notificacion(supervisor, TipoEventoEnum.REVISION_VENCIDA)));

        List<NotificacionResponse> response = notificacionService.listar(supervisor);

        assertThat(response.getFirst().getMensaje())
                .contains("SOL-2026-000001")
                .contains("venció");
    }

    private NotificacionEntity notificacion(UsuarioEntity user, TipoEventoEnum tipo) {
        NotificacionEntity notificacion = new NotificacionEntity();
        ReflectionTestUtils.setField(notificacion, "id", 5);
        ReflectionTestUtils.setField(notificacion, "creadoEn", LocalDateTime.of(2026, 11, 27, 12, 0));
        notificacion.setDestinatario(user);
        notificacion.setSolicitud(solicitud(user));
        notificacion.setTipoEvento(tipo);
        notificacion.setLeida(false);
        notificacion.setClaveEvento(tipo.name() + ":1:1");
        return notificacion;
    }

    private SolicitudEntity solicitud(UsuarioEntity solicitante) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        solicitud.setCodigo("SOL-2026-000001");
        solicitud.setTitulo("Solicitud");
        solicitud.setDescripcion("Descripción");
        solicitud.setUbicacion("Laboratorio");
        solicitud.setEstado(EstadoSolicitudEnum.RESUELTA);
        solicitud.setSolicitante(solicitante);
        return solicitud;
    }

    private UsuarioEntity user(Integer id, RolEnum rol) {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", id);
        user.setNombres("Ana");
        user.setApellidos("Perez");
        user.setCorreo("ana" + id + "@sigsu.local");
        user.setPasswordHash("$2a$10$hash");
        user.setRol(rol);
        user.setActivo(true);
        return user;
    }
}
