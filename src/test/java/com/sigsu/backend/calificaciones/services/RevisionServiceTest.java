package com.sigsu.backend.calificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.dtos.CerrarRevisionRequest;
import com.sigsu.backend.calificaciones.dtos.RevisionResponse;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.calificaciones.repositories.RevisionRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RevisionServiceTest {

    private static final LocalDateTime VENCE = LocalDateTime.of(2026, 11, 30, 16, 0);

    @Mock
    private RevisionRepository revisionRepository;

    @Mock
    private SlaService slaService;

    private RevisionService revisionService;
    private SolicitudEntity solicitud;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-27T12:00:00Z"), ZoneOffset.UTC);
        revisionService = new RevisionService(revisionRepository, slaService, clock);
        solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        solicitud.setCodigo("SOL-2026-000001");
        solicitud.setPolitica(new PoliticaEntity());
        solicitud.setCalendarioVersion(1);
    }

    @Test
    @DisplayName("UT-REV-01 crea la revisión con 16 horas hábiles")
    void createsAReviewWithSixteenBusinessHours() {
        when(slaService.sumarHorasHabiles(any(), anyInt(), any(), any(Set.class))).thenReturn(VENCE);
        when(revisionRepository.findFirstBySolicitudIdAndCerradaEnIsNullOrderByIdDesc(1)).thenReturn(Optional.empty());
        when(revisionRepository.save(any(RevisionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RevisionEntity revision = revisionService.registrarPorNotaBaja(solicitud, 2);

        assertThat(revision.getSolicitud()).isSameAs(solicitud);
        assertThat(revision.getCausa()).contains("nota 2");
        assertThat(revision.getVenceEn()).isEqualTo(VENCE);
    }

    @Test
    @DisplayName("UT-REV-02 actualiza la tarea abierta sin duplicarla")
    void updatesTheOpenTask() {
        RevisionEntity abierta = new RevisionEntity();
        ReflectionTestUtils.setField(abierta, "id", 5);
        abierta.setSolicitud(solicitud);
        abierta.setCausa("Calificación baja de la atención (nota 2)");
        when(slaService.sumarHorasHabiles(any(), anyInt(), any(), any(Set.class))).thenReturn(VENCE);
        when(revisionRepository.findFirstBySolicitudIdAndCerradaEnIsNullOrderByIdDesc(1))
                .thenReturn(Optional.of(abierta));
        when(revisionRepository.save(any(RevisionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RevisionEntity revision = revisionService.registrarPorNotaBaja(solicitud, 1);

        assertThat(revision.getId()).isEqualTo(5);
        assertThat(revision.getCausa()).contains("nota 1");
    }

    @Test
    @DisplayName("UT-REV-03 cierra la revisión con causa, acción y supervisor")
    void closesTheReview() {
        RevisionEntity revision = new RevisionEntity();
        ReflectionTestUtils.setField(revision, "id", 5);
        revision.setSolicitud(solicitud);
        revision.setCausa("Calificación baja de la atención (nota 2)");
        revision.setVenceEn(VENCE);
        UsuarioEntity supervisor = supervisor();
        when(revisionRepository.findById(5)).thenReturn(Optional.of(revision));

        CerrarRevisionRequest request = new CerrarRevisionRequest();
        request.setCausa("Demora en la atención");
        request.setAccion("Se reforzó el turno de atención");

        RevisionResponse response = revisionService.cerrar(5, request, supervisor);

        assertThat(response.getCausa()).isEqualTo("Demora en la atención");
        assertThat(response.getAccion()).isEqualTo("Se reforzó el turno de atención");
        assertThat(response.getCerradaEn()).isNotNull();
        assertThat(response.getSupervisorId()).isEqualTo(9);
    }

    @Test
    @DisplayName("UT-REV-04 rechaza cerrar una revisión ya cerrada")
    void rejectsClosingAClosedReview() {
        RevisionEntity revision = new RevisionEntity();
        ReflectionTestUtils.setField(revision, "id", 5);
        revision.setSolicitud(solicitud);
        revision.setCerradaEn(LocalDateTime.of(2026, 11, 27, 10, 0));
        when(revisionRepository.findById(5)).thenReturn(Optional.of(revision));

        CerrarRevisionRequest request = new CerrarRevisionRequest();
        request.setCausa("Causa");
        request.setAccion("Acción");

        assertThatThrownBy(() -> revisionService.cerrar(5, request, supervisor()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La revisión ya está cerrada");
    }

    @Test
    @DisplayName("UT-REV-05 rechaza una revisión inexistente")
    void rejectsUnknownReview() {
        when(revisionRepository.findById(99)).thenReturn(Optional.empty());

        CerrarRevisionRequest request = new CerrarRevisionRequest();
        request.setCausa("Causa");
        request.setAccion("Acción");

        assertThatThrownBy(() -> revisionService.cerrar(99, request, supervisor()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Revisión no encontrada");
    }

    @Test
    @DisplayName("UT-REV-06 lista solo las revisiones abiertas")
    void listsOpenReviews() {
        RevisionEntity revision = new RevisionEntity();
        ReflectionTestUtils.setField(revision, "id", 5);
        revision.setSolicitud(solicitud);
        revision.setCausa("Causa");
        revision.setVenceEn(VENCE);
        when(revisionRepository.findByCerradaEnIsNullOrderByVenceEnAsc()).thenReturn(List.of(revision));

        assertThat(revisionService.listarAbiertas()).hasSize(1);
    }

    private UsuarioEntity supervisor() {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", 9);
        user.setNombres("Marta");
        user.setApellidos("Diaz");
        user.setCorreo("marta@sigsu.local");
        user.setPasswordHash("$2a$10$hash");
        user.setRol(RolEnum.SUPERVISOR);
        user.setActivo(true);
        return user;
    }
}
