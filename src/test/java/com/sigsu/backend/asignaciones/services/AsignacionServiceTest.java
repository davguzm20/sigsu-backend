package com.sigsu.backend.asignaciones.services;

import com.sigsu.backend.asignaciones.dtos.AsignacionResponse;
import com.sigsu.backend.asignaciones.dtos.AsignarTecnicoRequest;
import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.catalogos.entities.AreaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsignacionServiceTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AsignacionRepository asignacionRepository;

    @Mock
    private HistorialEstadoRepository historialEstadoRepository;

    @Mock
    private NotificacionService notificacionService;

    @InjectMocks
    private AsignacionService asignacionService;

    @BeforeEach
    void returnsSavedEntities() {
        lenient().when(asignacionRepository.save(any(AsignacionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(historialEstadoRepository.save(any(HistorialEstadoEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("UT-ASG-01 rechaza asignar una solicitud sin categoría")
    void rejectsAssignmentWithoutCategory() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.EN_EVALUACION);
        solicitud.setCategoria(null);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));

        assertThatThrownBy(() -> asignacionService.asignar(1, request(2), supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud debe tener categoría, prioridad y área antes de asignar un técnico");
    }

    @Test
    @DisplayName("UT-ASG-02 rechaza asignar una solicitud sin prioridad")
    void rejectsAssignmentWithoutPriority() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.EN_EVALUACION);
        solicitud.setPrioridad(null);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));

        assertThatThrownBy(() -> asignacionService.asignar(1, request(2), supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud debe tener categoría, prioridad y área antes de asignar un técnico");
    }

    @Test
    @DisplayName("UT-ASG-03 la primera asignación deja la solicitud en ASIGNADA")
    void firstAssignmentChangesState() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.EN_EVALUACION);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(user(2, RolEnum.TECNICO, true)));
        when(asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(Optional.empty());

        AsignacionResponse response = asignacionService.asignar(1, request(2), supervisor());

        assertThat(response.getSolicitudId()).isEqualTo(1);
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.ASIGNADA);
        assertThat(response.getSupervisorId()).isEqualTo(3);
        verify(historialEstadoRepository).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-ASG-04 rechaza la primera asignación fuera de EN_EVALUACION")
    void rejectsFirstAssignmentOutsideEvaluation() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.REGISTRADA);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(user(2, RolEnum.TECNICO, true)));
        when(asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> asignacionService.asignar(1, request(2), supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud debe estar en evaluación para la primera asignación");

        verify(asignacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("UT-ASG-05 la reasignación cierra la anterior y conserva el estado")
    void reassignmentKeepsState() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.EN_ATENCION);
        AsignacionEntity activa = new AsignacionEntity();
        activa.setTecnico(user(4, RolEnum.TECNICO, true));
        activa.setSolicitud(solicitud);
        activa.setAsignadaEn(LocalDateTime.now().minusDays(2));

        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(user(2, RolEnum.TECNICO, true)));
        when(asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(Optional.of(activa));

        AsignacionResponse response = asignacionService.asignar(1, request(2), supervisor());

        assertThat(response.getTecnicoId()).isEqualTo(2);
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.EN_ATENCION);
        assertThat(activa.getFinalizadaEn()).isNotNull();
        verify(historialEstadoRepository, never()).save(any());
    }

    @Test
    @DisplayName("UT-ASG-06 rechaza reasignar fuera de ASIGNADA o EN_ATENCION")
    void rejectsReassignmentOutsideAllowedStates() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA);
        AsignacionEntity activa = new AsignacionEntity();
        activa.setTecnico(user(4, RolEnum.TECNICO, true));
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(user(2, RolEnum.TECNICO, true)));
        when(asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(Optional.of(activa));

        assertThatThrownBy(() -> asignacionService.asignar(1, request(2), supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Solo se puede reasignar una solicitud asignada o en atención");
    }

    @Test
    @DisplayName("UT-ASG-07 rechaza reasignar al mismo técnico")
    void rejectsSameTechnician() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.ASIGNADA);
        AsignacionEntity activa = new AsignacionEntity();
        activa.setTecnico(user(2, RolEnum.TECNICO, true));
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(user(2, RolEnum.TECNICO, true)));
        when(asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(Optional.of(activa));

        assertThatThrownBy(() -> asignacionService.asignar(1, request(2), supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud ya está asignada a ese técnico");
    }

    @Test
    @DisplayName("UT-ASG-08 rechaza una solicitud inexistente")
    void rejectsUnknownRequest() {
        when(solicitudRepository.findByIdForUpdate(9999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> asignacionService.asignar(9999, request(2), supervisor()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Solicitud no encontrada");
    }

    @Test
    @DisplayName("UT-ASG-09 rechaza un técnico inexistente")
    void rejectsUnknownTechnician() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud(EstadoSolicitudEnum.EN_EVALUACION)));
        when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> asignacionService.asignar(1, request(99), supervisor()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Técnico no encontrado");
    }

    @Test
    @DisplayName("UT-ASG-10 rechaza un usuario que no es técnico")
    void rejectsUserWithoutTechnicianRole() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud(EstadoSolicitudEnum.EN_EVALUACION)));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(user(2, RolEnum.SOLICITANTE, true)));

        assertThatThrownBy(() -> asignacionService.asignar(1, request(2), supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El usuario indicado no tiene el rol de técnico");
    }

    @Test
    @DisplayName("UT-ASG-11 rechaza un técnico desactivado")
    void rejectsInactiveTechnician() {
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud(EstadoSolicitudEnum.EN_EVALUACION)));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(user(2, RolEnum.TECNICO, false)));

        assertThatThrownBy(() -> asignacionService.asignar(1, request(2), supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El técnico indicado está desactivado");
    }

    private SolicitudEntity solicitud(EstadoSolicitudEnum estado) {
        CategoriaEntity categoria = new CategoriaEntity();
        categoria.setCodigo("REDES");
        categoria.setNombre("Redes");
        PrioridadEntity prioridad = new PrioridadEntity();
        prioridad.setCodigo("ALTA");
        prioridad.setNombre("Alta");
        prioridad.setNivel((byte) 3);
        AreaEntity area = new AreaEntity();
        area.setCodigo("SISTEMAS");
        area.setNombre("Sistemas");

        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        solicitud.setCodigo("SOL-2026-000001");
        solicitud.setTitulo("Falla de red");
        solicitud.setDescripcion("Sin conexión");
        solicitud.setUbicacion("Laboratorio 3");
        solicitud.setEstado(estado);
        solicitud.setCategoria(categoria);
        solicitud.setPrioridad(prioridad);
        solicitud.setArea(area);
        return solicitud;
    }

    private AsignarTecnicoRequest request(Integer tecnicoId) {
        AsignarTecnicoRequest request = new AsignarTecnicoRequest();
        request.setTecnicoId(tecnicoId);
        return request;
    }

    private UsuarioEntity supervisor() {
        return user(3, RolEnum.SUPERVISOR, true);
    }

    private UsuarioEntity user(Integer id, RolEnum rol, boolean activo) {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", id);
        user.setNombres(rol == RolEnum.TECNICO ? "Luis" : "Marta");
        user.setApellidos(rol == RolEnum.TECNICO ? "Gomez" : "Diaz");
        user.setCorreo("usuario" + id + "@sigsu.local");
        user.setPasswordHash("$2a$10$hash");
        user.setRol(rol);
        user.setActivo(activo);
        return user;
    }
}
