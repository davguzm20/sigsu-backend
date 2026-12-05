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
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalificacionServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 27, 12, 0);

    @Mock
    private CalificacionRepository calificacionRepository;

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private RevisionService revisionService;

    @Mock
    private NotificacionService notificacionService;

    private CalificacionService calificacionService;
    private UsuarioEntity solicitante;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-27T12:00:00Z"), ZoneOffset.UTC);
        calificacionService = new CalificacionService(calificacionRepository, solicitudRepository, revisionService,
                notificacionService, clock);
        solicitante = user(1, RolEnum.SOLICITANTE);
    }

    @Test
    @DisplayName("UT-CAL-01 registra la primera calificación del dueño")
    void registersTheFirstRating() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(2), null);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(calificacionRepository.existsBySolicitudId(1)).thenReturn(false);
        when(calificacionRepository.save(any(CalificacionEntity.class))).thenReturn(calificacion((byte) 4));
        when(calificacionRepository.findBySolicitudIdOrderByCreadoEnAscIdAsc(1))
                .thenReturn(List.of(calificacion((byte) 4)));

        CalificacionResponse response = calificacionService.registrar(1, request(4, "Bien"), solicitante);

        assertThat(response.getNota()).isEqualTo(4);
        assertThat(response.getHistorial()).hasSize(1);
    }

    @Test
    @DisplayName("UT-CAL-02 rechaza calificar una solicitud ajena")
    void rejectsForeignRequest() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(2), null)));

        assertThatThrownBy(() -> calificacionService.registrar(1, request(4, null), user(2, RolEnum.SOLICITANTE)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("La solicitud no pertenece al solicitante autenticado");
    }

    @Test
    @DisplayName("UT-CAL-03 rechaza una segunda nota por el POST")
    void rejectsSecondRating() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(2), null)));
        when(calificacionRepository.existsBySolicitudId(1)).thenReturn(true);

        assertThatThrownBy(() -> calificacionService.registrar(1, request(5, null), solicitante))
                .isInstanceOf(ConflictException.class)
                .hasMessage("La solicitud ya tiene una calificación y debe usar la edición");

        verify(calificacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("UT-CAL-04 rechaza calificar fuera de las 168 horas")
    void rejectsExpiredWindow() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(169), null)));

        assertThatThrownBy(() -> calificacionService.registrar(1, request(5, null), solicitante))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El plazo de 168 horas para calificar ya venció");
    }

    @Test
    @DisplayName("UT-CAL-05 bloquea la nota durante una reapertura")
    void blocksRatingDuringReopening() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.EN_ATENCION, null, null, null)));

        assertThatThrownBy(() -> calificacionService.registrar(1, request(5, null), solicitante))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud no está en un estado calificable");
    }

    @Test
    @DisplayName("UT-CAL-06 rechaza calificar una duplicada")
    void rejectsDuplicatedRequest() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.CERRADA, TipoCierreEnum.DUPLICADA, AHORA.minusHours(2), AHORA)));

        assertThatThrownBy(() -> calificacionService.registrar(1, request(5, null), solicitante))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Las solicitudes duplicadas no se pueden calificar");
    }

    @Test
    @DisplayName("UT-CAL-07 una nota de 1 o 2 crea la revisión y notifica")
    void createsReviewForLowRating() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(2), null);
        RevisionEntity revision = new RevisionEntity();
        ReflectionTestUtils.setField(revision, "id", 5);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(calificacionRepository.existsBySolicitudId(1)).thenReturn(false);
        when(calificacionRepository.save(any(CalificacionEntity.class))).thenReturn(calificacion((byte) 2));
        when(calificacionRepository.findBySolicitudIdOrderByCreadoEnAscIdAsc(1))
                .thenReturn(List.of(calificacion((byte) 2)));
        when(revisionService.registrarPorNotaBaja(solicitud, 2)).thenReturn(revision);

        calificacionService.registrar(1, request(2, "Mal"), solicitante);

        verify(revisionService).registrarPorNotaBaja(solicitud, 2);
        verify(notificacionService).notificarRevision(solicitud, 5);
    }

    @Test
    @DisplayName("UT-CAL-08 la edición agrega una fila y conserva el historial")
    void editsByAppendingARow() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(2), null);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(calificacionRepository.existsBySolicitudId(1)).thenReturn(true);
        when(calificacionRepository.save(any(CalificacionEntity.class))).thenReturn(calificacion((byte) 3));
        when(calificacionRepository.findBySolicitudIdOrderByCreadoEnAscIdAsc(1))
                .thenReturn(List.of(calificacion((byte) 5), calificacion((byte) 3)));

        CalificacionResponse response = calificacionService.editar(1, request(3, "Regular"), solicitante);

        assertThat(response.getNota()).isEqualTo(3);
        assertThat(response.getHistorial()).hasSize(2);
    }

    @Test
    @DisplayName("UT-CAL-09 permite calificar una cerrada por resolución")
    void allowsRatingAClosedResolution() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.CERRADA, TipoCierreEnum.RESUELTA, AHORA.minusHours(3), AHORA.minusHours(1))));
        when(calificacionRepository.existsBySolicitudId(1)).thenReturn(false);
        when(calificacionRepository.save(any(CalificacionEntity.class))).thenReturn(calificacion((byte) 5));
        when(calificacionRepository.findBySolicitudIdOrderByCreadoEnAscIdAsc(1))
                .thenReturn(List.of(calificacion((byte) 5)));

        assertThat(calificacionService.registrar(1, request(5, null), solicitante).getNota()).isEqualTo(5);
    }

    @Test
    @DisplayName("UT-CAL-10 el historial de calificación identifica al autor")
    void includesTheAuthorInTheHistory() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(2), null);
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));
        when(calificacionRepository.findBySolicitudIdOrderByCreadoEnAscIdAsc(1))
                .thenReturn(List.of(calificacion(solicitud, (byte) 5)));

        CalificacionResponse response = calificacionService.consultar(1, solicitante);

        assertThat(response.getHistorial().getFirst().getAutorId()).isEqualTo(1);
        assertThat(response.getHistorial().getFirst().getAutorNombre()).isEqualTo("Ana Perez");
    }

    @Test
    @DisplayName("UT-CAL-12 la edición conserva el autor en cada entrada")
    void keepsTheAuthorOnEdit() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA, null, AHORA.minusHours(2), null);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(calificacionRepository.existsBySolicitudId(1)).thenReturn(true);
        when(calificacionRepository.save(any(CalificacionEntity.class)))
                .thenReturn(calificacion(solicitud, (byte) 3));
        when(calificacionRepository.findBySolicitudIdOrderByCreadoEnAscIdAsc(1))
                .thenReturn(List.of(calificacion(solicitud, (byte) 5), calificacion(solicitud, (byte) 3)));

        CalificacionResponse response = calificacionService.editar(1, request(3, "Regular"), solicitante);

        assertThat(response.getHistorial()).hasSize(2);
        assertThat(response.getHistorial())
                .allSatisfy(item -> {
                    assertThat(item.getAutorId()).isEqualTo(1);
                    assertThat(item.getAutorNombre()).isEqualTo("Ana Perez");
                });
    }

    private CalificacionRequest request(int nota, String comentario) {
        CalificacionRequest request = new CalificacionRequest();
        request.setNota(nota);
        request.setComentario(comentario);
        return request;
    }

    private CalificacionEntity calificacion(byte nota) {
        CalificacionEntity calificacion = new CalificacionEntity();
        ReflectionTestUtils.setField(calificacion, "id", 1);
        ReflectionTestUtils.setField(calificacion, "creadoEn", AHORA);
        calificacion.setNota(nota);
        return calificacion;
    }

    private CalificacionEntity calificacion(SolicitudEntity solicitud, byte nota) {
        CalificacionEntity calificacion = calificacion(nota);
        calificacion.setSolicitud(solicitud);
        return calificacion;
    }

    private SolicitudEntity solicitud(EstadoSolicitudEnum estado, TipoCierreEnum tipoCierre,
                                      LocalDateTime resueltaEn, LocalDateTime cerradaEn) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        solicitud.setCodigo("SOL-2026-000001");
        solicitud.setTitulo("Solicitud");
        solicitud.setDescripcion("Descripción");
        solicitud.setUbicacion("Laboratorio");
        solicitud.setEstado(estado);
        solicitud.setTipoCierre(tipoCierre);
        solicitud.setResueltaEn(resueltaEn);
        solicitud.setCerradaEn(cerradaEn);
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
