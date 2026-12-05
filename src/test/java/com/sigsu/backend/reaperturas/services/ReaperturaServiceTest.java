package com.sigsu.backend.reaperturas.services;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ConflictException;
import com.sigsu.backend.common.exceptions.ForbiddenException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.reaperturas.dtos.DecisionReaperturaEnum;
import com.sigsu.backend.reaperturas.dtos.DecisionReaperturaRequest;
import com.sigsu.backend.reaperturas.dtos.ReaperturaResponse;
import com.sigsu.backend.reaperturas.entities.EstadoReaperturaEnum;
import com.sigsu.backend.reaperturas.entities.ReaperturaEntity;
import com.sigsu.backend.reaperturas.repositories.ReaperturaRepository;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReaperturaServiceTest {

    @Mock
    private ReaperturaRepository reaperturaRepository;

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private AsignacionRepository asignacionRepository;

    @Mock
    private HistorialEstadoRepository historialEstadoRepository;

    @Mock
    private NotificacionService notificacionService;

    @Mock
    private SlaService slaService;

    private ReaperturaService reaperturaService;
    private UsuarioEntity solicitante;
    private UsuarioEntity supervisor;

    @BeforeEach
    void setUp() {
        reaperturaService = new ReaperturaService(reaperturaRepository, solicitudRepository, asignacionRepository,
                historialEstadoRepository, notificacionService, slaService);
        solicitante = user(1, RolEnum.SOLICITANTE);
        supervisor = user(3, RolEnum.SUPERVISOR);
    }

    @Test
    @DisplayName("UT-REA-01 el dueño pide la reapertura de una solicitud resuelta")
    void requestsReopening() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(reaperturaRepository.existsBySolicitudIdAndEstado(1, EstadoReaperturaEnum.PENDIENTE))
                .thenReturn(false);
        when(reaperturaRepository.save(any(ReaperturaEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReaperturaResponse response = reaperturaService.solicitar(1, solicitante);

        assertThat(response.getEstado()).isEqualTo("PENDIENTE");
        assertThat(response.getSolicitadaEn()).isNotNull();
        verify(notificacionService).notificarReaperturaSolicitada(any(), any());
    }

    @Test
    @DisplayName("UT-REA-02 rechaza una reapertura ajena")
    void rejectsForeignRequest() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.RESUELTA)));

        assertThatThrownBy(() -> reaperturaService.solicitar(1, user(2, RolEnum.SOLICITANTE)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("La solicitud no pertenece al solicitante autenticado");
    }

    @Test
    @DisplayName("UT-REA-03 rechaza pedir reapertura fuera de RESUELTA")
    void rejectsInvalidState() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.EN_ATENCION)));

        assertThatThrownBy(() -> reaperturaService.solicitar(1, solicitante))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Solo se puede pedir la reapertura de una solicitud resuelta");
    }

    @Test
    @DisplayName("UT-REA-04 rechaza una segunda reapertura pendiente")
    void rejectsSecondPendingRequest() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.RESUELTA)));
        when(reaperturaRepository.existsBySolicitudIdAndEstado(1, EstadoReaperturaEnum.PENDIENTE))
                .thenReturn(true);

        assertThatThrownBy(() -> reaperturaService.solicitar(1, solicitante))
                .isInstanceOf(ConflictException.class)
                .hasMessage("La solicitud ya tiene una reapertura pendiente");
    }

    @Test
    @DisplayName("UT-REA-05 aprobar copia la solución y el técnico anterior")
    void approvesAndCopiesThePreviousSolution() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA);
        solicitud.setSolucion("Se cambió el switch");
        solicitud.setResueltaEn(LocalDateTime.of(2026, 11, 26, 18, 0));
        AsignacionEntity asignacion = new AsignacionEntity();
        asignacion.setTecnico(user(2, RolEnum.TECNICO));
        ReaperturaEntity reapertura = pendiente(solicitud);

        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(reaperturaRepository.findByIdAndSolicitudId(7, 1)).thenReturn(Optional.of(reapertura));
        when(asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(Optional.of(asignacion));
        when(historialEstadoRepository.save(any(HistorialEstadoEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReaperturaResponse response = reaperturaService.decidir(1, 7, decision(DecisionReaperturaEnum.APROBAR),
                supervisor);

        assertThat(response.getEstado()).isEqualTo("APROBADA");
        assertThat(response.getSolucionAnterior()).isEqualTo("Se cambió el switch");
        assertThat(response.getTecnicoAnteriorId()).isEqualTo(2);
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.EN_ATENCION);
        assertThat(solicitud.getResueltaEn()).isNull();
        assertThat(solicitud.getSolucion()).isNull();
        verify(historialEstadoRepository).save(any(HistorialEstadoEntity.class));
        verify(notificacionService).notificarDecisionReapertura(solicitud, 7);
    }

    @Test
    @DisplayName("UT-REA-06 rechazar mantiene la solicitud resuelta")
    void rejectsAndKeepsTheState() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA);
        ReaperturaEntity reapertura = pendiente(solicitud);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(reaperturaRepository.findByIdAndSolicitudId(7, 1)).thenReturn(Optional.of(reapertura));

        ReaperturaResponse response = reaperturaService.decidir(1, 7, decision(DecisionReaperturaEnum.RECHAZAR),
                supervisor);

        assertThat(response.getEstado()).isEqualTo("RECHAZADA");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.RESUELTA);
        verify(historialEstadoRepository, never()).save(any());
    }

    @Test
    @DisplayName("UT-REA-07 rechaza decidir una reapertura ya decidida")
    void rejectsAlreadyDecided() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA);
        ReaperturaEntity reapertura = pendiente(solicitud);
        reapertura.setEstado(EstadoReaperturaEnum.RECHAZADA);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(reaperturaRepository.findByIdAndSolicitudId(7, 1)).thenReturn(Optional.of(reapertura));

        assertThatThrownBy(() -> reaperturaService.decidir(1, 7, decision(DecisionReaperturaEnum.APROBAR),
                supervisor))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La reapertura ya fue decidida");
    }

    @Test
    @DisplayName("UT-REA-08 devuelve el id de la reapertura pendiente")
    void returnsPendingId() {
        ReaperturaEntity reapertura = pendiente(solicitud(EstadoSolicitudEnum.RESUELTA));
        when(reaperturaRepository.findFirstBySolicitudIdAndEstadoOrderBySolicitadaEnDesc(
                1, EstadoReaperturaEnum.PENDIENTE)).thenReturn(Optional.of(reapertura));

        assertThat(reaperturaService.pendienteId(1)).isEqualTo(7);
    }

    @Test
    @DisplayName("UT-REA-09 devuelve null sin reapertura pendiente")
    void returnsNullWithoutPendingReopening() {
        when(reaperturaRepository.findFirstBySolicitudIdAndEstadoOrderBySolicitadaEnDesc(
                1, EstadoReaperturaEnum.PENDIENTE)).thenReturn(Optional.empty());

        assertThat(reaperturaService.pendienteId(1)).isNull();
    }

    @Test
    @DisplayName("UT-REA-10 decide dentro de la ventana de revisión")
    void decidesWithinTheWindow() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA);
        ReaperturaEntity reapertura = pendiente(solicitud);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(reaperturaRepository.findByIdAndSolicitudId(7, 1)).thenReturn(Optional.of(reapertura));
        when(slaService.vencida(solicitud)).thenReturn(false);

        ReaperturaResponse response = reaperturaService.decidir(1, 7,
                decision(DecisionReaperturaEnum.RECHAZAR), supervisor);

        assertThat(response.getEstado()).isEqualTo("RECHAZADA");
        verify(slaService).vencida(solicitud);
    }

    @Test
    @DisplayName("UT-REA-11 rechaza decidir fuera de la ventana")
    void rejectsDecisionAfterTheWindow() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA);
        ReaperturaEntity reapertura = pendiente(solicitud);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(reaperturaRepository.findByIdAndSolicitudId(7, 1)).thenReturn(Optional.of(reapertura));
        when(slaService.vencida(solicitud)).thenReturn(true);

        assertThatThrownBy(() -> reaperturaService.decidir(1, 7,
                decision(DecisionReaperturaEnum.APROBAR), supervisor))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El plazo para decidir la reapertura ya venció");

        assertThat(reapertura.getEstado()).isEqualTo(EstadoReaperturaEnum.PENDIENTE);
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.RESUELTA);
        verify(notificacionService, never()).notificarDecisionReapertura(any(), any());
    }

    @Test
    @DisplayName("UT-REA-13 rechaza una reapertura inexistente")
    void rejectsUnknownReopening() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(
                solicitud(EstadoSolicitudEnum.RESUELTA)));
        when(reaperturaRepository.findByIdAndSolicitudId(7, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reaperturaService.decidir(1, 7,
                decision(DecisionReaperturaEnum.APROBAR), supervisor))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Reapertura no encontrada");
    }

    private ReaperturaEntity pendiente(SolicitudEntity solicitud) {
        ReaperturaEntity reapertura = new ReaperturaEntity();
        ReflectionTestUtils.setField(reapertura, "id", 7);
        reapertura.setSolicitud(solicitud);
        reapertura.setEstado(EstadoReaperturaEnum.PENDIENTE);
        reapertura.setSolicitadaEn(LocalDateTime.of(2026, 11, 26, 20, 0));
        return reapertura;
    }

    private DecisionReaperturaRequest decision(DecisionReaperturaEnum decision) {
        DecisionReaperturaRequest request = new DecisionReaperturaRequest();
        request.setDecision(decision);
        request.setMotivo("El problema persiste");
        return request;
    }

    private SolicitudEntity solicitud(EstadoSolicitudEnum estado) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        solicitud.setCodigo("SOL-2026-000001");
        solicitud.setTitulo("Solicitud");
        solicitud.setDescripcion("Descripción");
        solicitud.setUbicacion("Laboratorio");
        solicitud.setEstado(estado);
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
