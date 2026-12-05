package com.sigsu.backend.solicitudes.services;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.calificaciones.services.CalificacionService;
import com.sigsu.backend.catalogos.entities.AreaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.catalogos.repositories.AreaRepository;
import com.sigsu.backend.catalogos.repositories.CategoriaRepository;
import com.sigsu.backend.catalogos.repositories.PrioridadRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ForbiddenException;
import com.sigsu.backend.common.exceptions.SolicitudDuplicadaException;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.reaperturas.services.ReaperturaService;
import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.dtos.CambiarEstadoRequest;
import com.sigsu.backend.solicitudes.dtos.ClasificarSolicitudRequest;
import com.sigsu.backend.solicitudes.dtos.CrearSolicitudRequest;
import com.sigsu.backend.solicitudes.dtos.SolicitudResponse;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SeguimientoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SolicitudServiceTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private SeguimientoRepository seguimientoRepository;

    @Mock
    private AsignacionRepository asignacionRepository;

    @Mock
    private HistorialEstadoRepository historialEstadoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private PrioridadRepository prioridadRepository;

    @Mock
    private AreaRepository areaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SlaService slaService;

    @Mock
    private DuplicadoService duplicadoService;

    @Mock
    private NotificacionService notificacionService;

    @Mock
    private ReaperturaService reaperturaService;

    @Mock
    private CalificacionService calificacionService;

    @InjectMocks
    private SolicitudService solicitudService;

    @Test
    @DisplayName("UT-SOL-01 mueve de REGISTRADA a EN_EVALUACION y registra historial")
    void movesFromRegistradaToEnEvaluacion() {
        SolicitudEntity solicitud = given(EstadoSolicitudEnum.REGISTRADA);
        givenHistorySave();

        SolicitudResponse response = solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_EVALUACION),
                user(RolEnum.SUPERVISOR));

        assertThat(response.getEstado()).isEqualTo("EN_EVALUACION");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.EN_EVALUACION);
        verify(historialEstadoRepository).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-02 mueve de EN_EVALUACION a ASIGNADA con asignación activa")
    void movesFromEnEvaluacionToAsignada() {
        SolicitudEntity solicitud = given(EstadoSolicitudEnum.EN_EVALUACION);
        givenHistorySave();
        when(asignacionRepository.existsBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(true);

        SolicitudResponse response = solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.ASIGNADA),
                user(RolEnum.SUPERVISOR));

        assertThat(response.getEstado()).isEqualTo("ASIGNADA");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.ASIGNADA);
    }

    @Test
    @DisplayName("UT-SOL-03 mueve de ASIGNADA a EN_ATENCION con el técnico asignado")
    void movesFromAsignadaToEnAtencion() {
        SolicitudEntity solicitud = given(EstadoSolicitudEnum.ASIGNADA);
        givenHistorySave();
        when(asignacionRepository.existsBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(true);
        when(asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(1, 10)).thenReturn(true);

        SolicitudResponse response = solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_ATENCION),
                user(10, RolEnum.TECNICO));

        assertThat(response.getEstado()).isEqualTo("EN_ATENCION");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitudEnum.EN_ATENCION);
    }

    @Test
    @DisplayName("UT-SOL-04 mueve de EN_ATENCION a RESUELTA y escribe resueltaEn")
    void movesFromEnAtencionToResuelta() {
        SolicitudEntity solicitud = given(EstadoSolicitudEnum.EN_ATENCION);
        givenHistorySave();
        when(asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(1, 10)).thenReturn(true);
        CambiarEstadoRequest request = request(EstadoSolicitudEnum.RESUELTA);
        request.setSolucion("Se cambió el switch");

        SolicitudResponse response = solicitudService.cambiarEstado(1, request, user(10, RolEnum.TECNICO));

        assertThat(response.getEstado()).isEqualTo("RESUELTA");
        assertThat(solicitud.getResueltaEn()).isNotNull();
    }

    @Test
    @DisplayName("UT-SOL-05 mueve de RESUELTA a CERRADA con tipo RESUELTA y escribe cerradaEn")
    void movesFromResueltaToCerrada() {
        SolicitudEntity solicitud = given(EstadoSolicitudEnum.RESUELTA);
        givenHistorySave();

        SolicitudResponse response = solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.CERRADA),
                user(RolEnum.SUPERVISOR));

        assertThat(response.getEstado()).isEqualTo("CERRADA");
        assertThat(solicitud.getCerradaEn()).isNotNull();
        assertThat(solicitud.getTipoCierre()).isEqualTo(TipoCierreEnum.RESUELTA);
    }

    @Test
    @DisplayName("UT-SOL-06 rechaza el cierre de una solicitud abierta sin tipo de duplicidad")
    void rejectsOpenClosureWithoutDuplicateType() {
        given(EstadoSolicitudEnum.REGISTRADA);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.CERRADA),
                user(RolEnum.SUPERVISOR)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El cierre de una solicitud abierta exige el tipo de cierre DUPLICADA");

        verify(historialEstadoRepository, never()).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-07 rechaza mover una solicitud CERRADA")
    void rejectsTransitionFromCerrada() {
        given(EstadoSolicitudEnum.CERRADA);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_EVALUACION),
                user(RolEnum.SUPERVISOR)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No se puede pasar de CERRADA a EN_EVALUACION");

        verify(historialEstadoRepository, never()).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-08 el técnico no puede reabrir una solicitud resuelta")
    void rejectsTechnicianReopening() {
        given(EstadoSolicitudEnum.RESUELTA);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_ATENCION),
                user(RolEnum.TECNICO)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Su rol no puede mover la solicitud de RESUELTA a EN_ATENCION");
    }

    @Test
    @DisplayName("UT-SOL-09 rechaza el salto de EN_EVALUACION a EN_ATENCION")
    void rejectsJumpFromEnEvaluacionToEnAtencion() {
        given(EstadoSolicitudEnum.EN_EVALUACION);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_ATENCION),
                user(10, RolEnum.TECNICO)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No se puede pasar de EN_EVALUACION a EN_ATENCION");

        verify(historialEstadoRepository, never()).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-10 rechaza al técnico en la transición del supervisor")
    void rejectsSupervisorTransitionWithTechnicianRole() {
        given(EstadoSolicitudEnum.REGISTRADA);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_EVALUACION),
                user(RolEnum.TECNICO)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Su rol no puede mover la solicitud de REGISTRADA a EN_EVALUACION");

        verify(historialEstadoRepository, never()).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-11 rechaza al supervisor en la transición del técnico")
    void rejectsTechnicianTransitionWithSupervisorRole() {
        given(EstadoSolicitudEnum.ASIGNADA);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_ATENCION),
                user(RolEnum.SUPERVISOR)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Su rol no puede mover la solicitud de ASIGNADA a EN_ATENCION");
    }

    @Test
    @DisplayName("UT-SOL-12 el técnico no asignado no puede mover la solicitud")
    void rejectsUnassignedTechnician() {
        given(EstadoSolicitudEnum.ASIGNADA);
        when(asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(1, 10)).thenReturn(false);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.EN_ATENCION),
                user(10, RolEnum.TECNICO)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Solo el técnico asignado puede mover la solicitud");
    }

    @Test
    @DisplayName("UT-SOL-13 rechaza resolver sin solución")
    void rejectsResolutionWithoutSolution() {
        given(EstadoSolicitudEnum.EN_ATENCION);
        when(asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(1, 10)).thenReturn(true);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.RESUELTA),
                user(10, RolEnum.TECNICO)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Para marcar la solicitud como resuelta hay que registrar la solución");

        verify(historialEstadoRepository, never()).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-14 rechaza asignar sin asignación activa")
    void rejectsAssignmentWithoutActiveAssignment() {
        given(EstadoSolicitudEnum.EN_EVALUACION);
        when(asignacionRepository.existsBySolicitudIdAndFinalizadaEnIsNull(1)).thenReturn(false);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.ASIGNADA),
                user(RolEnum.SUPERVISOR)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud necesita un técnico asignado para pasar a ese estado");
    }

    @Test
    @DisplayName("UT-SOL-16 cierra con historial de origen, destino y actor")
    void writesHistoryWhenClosing() {
        given(EstadoSolicitudEnum.RESUELTA);
        givenHistorySave();
        UsuarioEntity supervisor = user(RolEnum.SUPERVISOR);
        CambiarEstadoRequest request = request(EstadoSolicitudEnum.CERRADA);
        request.setObservacion("Cierre conforme");

        solicitudService.cambiarEstado(1, request, supervisor);

        ArgumentCaptor<HistorialEstadoEntity> captor = ArgumentCaptor.forClass(HistorialEstadoEntity.class);
        verify(historialEstadoRepository).save(captor.capture());
        HistorialEstadoEntity historial = captor.getValue();
        assertThat(historial.getEstadoOrigen()).isEqualTo(EstadoSolicitudEnum.RESUELTA);
        assertThat(historial.getEstadoDestino()).isEqualTo(EstadoSolicitudEnum.CERRADA);
        assertThat(historial.getActor()).isSameAs(supervisor);
        assertThat(historial.getCambiadoEn()).isNotNull();
        assertThat(historial.getObservacion()).isEqualTo("Cierre conforme");
    }

    @Test
    @DisplayName("UT-SOL-17 bloquea el cierre con una reapertura pendiente")
    void blocksClosureWithPendingReopening() {
        given(EstadoSolicitudEnum.RESUELTA);
        when(reaperturaService.hayPendiente(1)).thenReturn(true);

        assertThatThrownBy(() -> solicitudService.cambiarEstado(1, request(EstadoSolicitudEnum.CERRADA),
                user(RolEnum.SUPERVISOR)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Decida la reapertura pendiente antes de cerrar");
    }

    @Test
    @DisplayName("UT-SOL-18 genera el consecutivo del año y guarda la política y el calendario")
    void registersWithPolicyAndCalendar() {
        String prefix = "SOL-" + LocalDate.now().getYear() + "-";
        UsuarioEntity solicitante = user(1, RolEnum.SOLICITANTE);
        PoliticaEntity politica = new PoliticaEntity();
        ReflectionTestUtils.setField(politica, "id", 7);

        when(usuarioRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitante));
        when(duplicadoService.buscarCoincidencia(solicitante, "Falla de red", "Laboratorio 3"))
                .thenReturn(Optional.empty());
        when(slaService.politicaActiva()).thenReturn(politica);
        when(slaService.calendarioActivo()).thenReturn(4);
        when(solicitudRepository.findFirstByCodigoStartingWithOrderByCodigoDesc(prefix))
                .thenReturn(Optional.empty());
        when(solicitudRepository.save(any(SolicitudEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SolicitudResponse response = solicitudService.register(createRequest(), solicitante);

        assertThat(response.getCodigo()).isEqualTo(prefix + "000001");
        ArgumentCaptor<SolicitudEntity> captor = ArgumentCaptor.forClass(SolicitudEntity.class);
        verify(solicitudRepository).save(captor.capture());
        assertThat(captor.getValue().getPolitica()).isSameAs(politica);
        assertThat(captor.getValue().getCalendarioVersion()).isEqualTo(4);
    }

    @Test
    @DisplayName("UT-SOL-19 rechaza el registro duplicado con el código existente")
    void rejectsDuplicatedRegistration() {
        UsuarioEntity solicitante = user(1, RolEnum.SOLICITANTE);
        SolicitudEntity existente = solicitud(EstadoSolicitudEnum.REGISTRADA);
        ReflectionTestUtils.setField(existente, "id", 12);
        existente.setCodigo("SOL-2026-000012");

        when(usuarioRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitante));
        when(duplicadoService.buscarCoincidencia(solicitante, "Falla de red", "Laboratorio 3"))
                .thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> solicitudService.register(createRequest(), solicitante))
                .isInstanceOf(SolicitudDuplicadaException.class)
                .satisfies(ex -> {
                    SolicitudDuplicadaException duplicada = (SolicitudDuplicadaException) ex;
                    assertThat(duplicada.getSolicitudExistenteId()).isEqualTo(12);
                    assertThat(duplicada.getSolicitudExistenteCodigo()).isEqualTo("SOL-2026-000012");
                });

        verify(solicitudRepository, never()).save(any(SolicitudEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-20 clasificar cambia a EN_EVALUACION y registra historial")
    void classifiesAndChangesState() {
        SolicitudEntity solicitud = given(EstadoSolicitudEnum.REGISTRADA);
        givenHistorySave();
        when(categoriaRepository.findByIdAndActivoTrue(2)).thenReturn(Optional.of(categoria()));
        when(prioridadRepository.findByIdAndActivoTrue(3)).thenReturn(Optional.of(prioridad()));
        when(areaRepository.findByIdAndActivoTrue(4)).thenReturn(Optional.of(area()));
        when(slaService.limiteResolucion(solicitud)).thenReturn(LocalDateTime.of(2026, 11, 30, 16, 0));

        SolicitudResponse response = solicitudService.clasificar(1, clasificacion(), user(RolEnum.SUPERVISOR));

        assertThat(response.getEstado()).isEqualTo("EN_EVALUACION");
        assertThat(solicitud.getCategoria()).isNotNull();
        assertThat(solicitud.getPrioridad()).isNotNull();
        verify(historialEstadoRepository).save(any(HistorialEstadoEntity.class));
    }

    @Test
    @DisplayName("UT-SOL-21 una reclasificación no puede extender el plazo de resolución")
    void rejectsExtendedDeadlineOnReclassification() {
        SolicitudEntity solicitud = given(EstadoSolicitudEnum.EN_EVALUACION);
        solicitud.setPrioridad(prioridad());
        when(categoriaRepository.findByIdAndActivoTrue(2)).thenReturn(Optional.of(categoria()));
        when(prioridadRepository.findByIdAndActivoTrue(3)).thenReturn(Optional.of(prioridad()));
        when(areaRepository.findByIdAndActivoTrue(4)).thenReturn(Optional.of(area()));
        when(slaService.limiteResolucion(solicitud))
                .thenReturn(LocalDateTime.of(2026, 11, 30, 12, 0), LocalDateTime.of(2026, 12, 2, 12, 0));

        assertThatThrownBy(() -> solicitudService.clasificar(1, clasificacion(), user(RolEnum.SUPERVISOR)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La reclasificación no puede extender el plazo de resolución");
    }

    @Test
    @DisplayName("UT-ACC-01 el solicitante dueño consulta su solicitud")
    void ownerCanViewOwnRequest() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.REGISTRADA);
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));

        SolicitudResponse response = solicitudService.findDetail(1, user(1, RolEnum.SOLICITANTE));

        assertThat(response.getCodigo()).isEqualTo("SOL-2026-000001");
    }

    @Test
    @DisplayName("UT-ACC-02 el solicitante ajeno recibe 403")
    void rejectsForeignRequest() {
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud(EstadoSolicitudEnum.REGISTRADA)));

        assertThatThrownBy(() -> solicitudService.findDetail(1, user(2, RolEnum.SOLICITANTE)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("No tiene permiso para consultar esta solicitud");
    }

    @Test
    @DisplayName("UT-ACC-03 el técnico asignado consulta la solicitud")
    void assignedTechnicianCanViewRequest() {
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud(EstadoSolicitudEnum.ASIGNADA)));
        when(asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(1, 10)).thenReturn(true);

        SolicitudResponse response = solicitudService.findDetail(1, user(10, RolEnum.TECNICO));

        assertThat(response.getCodigo()).isEqualTo("SOL-2026-000001");
    }

    @Test
    @DisplayName("UT-ACC-04 el técnico no asignado recibe 403")
    void rejectsRequestForUnassignedTechnician() {
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud(EstadoSolicitudEnum.ASIGNADA)));
        when(asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(1, 10)).thenReturn(false);

        assertThatThrownBy(() -> solicitudService.findDetail(1, user(10, RolEnum.TECNICO)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("No tiene permiso para consultar esta solicitud");
    }

    @Test
    @DisplayName("UT-HIS-01 mezcla estados y asignaciones en orden cronológico")
    void mergesStateAndAssignmentEvents() {
        UsuarioEntity supervisor = user(3, RolEnum.SUPERVISOR);
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.EN_ATENCION);
        HistorialEstadoEntity estadoUno = historial(solicitud, 1, supervisor,
                LocalDateTime.of(2026, 11, 26, 10, 0), "Registro");
        HistorialEstadoEntity estadoDos = historial(solicitud, 2, supervisor,
                LocalDateTime.of(2026, 11, 26, 12, 0), "Atención");
        AsignacionEntity asignacion = asignacion(solicitud, user(2, RolEnum.TECNICO), supervisor,
                LocalDateTime.of(2026, 11, 26, 11, 0), null);

        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));
        when(historialEstadoRepository.findBySolicitudIdOrderByCambiadoEnAsc(1))
                .thenReturn(List.of(estadoUno, estadoDos));
        when(asignacionRepository.findBySolicitudIdOrderByAsignadaEnAsc(1))
                .thenReturn(List.of(asignacion));

        var eventos = solicitudService.findHistorial(1, supervisor);

        assertThat(eventos).extracting(evento -> evento.getTipo())
                .containsExactly("ESTADO", "ASIGNACION", "ESTADO");
    }

    @Test
    @DisplayName("UT-HIS-02 la asignación incluye técnico, supervisor y fechas")
    void includesAssignmentDetails() {
        UsuarioEntity supervisor = user(3, RolEnum.SUPERVISOR);
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.EN_ATENCION);
        AsignacionEntity asignacion = asignacion(solicitud, user(2, RolEnum.TECNICO), supervisor,
                LocalDateTime.of(2026, 11, 26, 11, 0), LocalDateTime.of(2026, 11, 27, 9, 0));

        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));
        when(historialEstadoRepository.findBySolicitudIdOrderByCambiadoEnAsc(1)).thenReturn(List.of());
        when(asignacionRepository.findBySolicitudIdOrderByAsignadaEnAsc(1)).thenReturn(List.of(asignacion));

        var evento = solicitudService.findHistorial(1, supervisor).getFirst();

        assertThat(evento.getTipo()).isEqualTo("ASIGNACION");
        assertThat(evento.getTecnicoId()).isEqualTo(2);
        assertThat(evento.getTecnicoNombre()).isEqualTo("Ana Perez");
        assertThat(evento.getAsignadaEn()).isNotNull();
        assertThat(evento.getFinalizadaEn()).isNotNull();
    }

    @Test
    @DisplayName("UT-HIS-03 una solicitud sin asignaciones solo muestra estados")
    void showsOnlyStateEventsWithoutAssignments() {
        UsuarioEntity supervisor = user(3, RolEnum.SUPERVISOR);
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.REGISTRADA);
        HistorialEstadoEntity estado = historial(solicitud, 1, supervisor,
                LocalDateTime.of(2026, 11, 26, 10, 0), "Registro");

        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));
        when(historialEstadoRepository.findBySolicitudIdOrderByCambiadoEnAsc(1)).thenReturn(List.of(estado));
        when(asignacionRepository.findBySolicitudIdOrderByAsignadaEnAsc(1)).thenReturn(List.of());

        var eventos = solicitudService.findHistorial(1, supervisor);

        assertThat(eventos).hasSize(1);
        assertThat(eventos.getFirst().getTipo()).isEqualTo("ESTADO");
    }

    private HistorialEstadoEntity historial(SolicitudEntity solicitud, Integer id, UsuarioEntity actor,
                                             LocalDateTime cambiadoEn, String observacion) {
        HistorialEstadoEntity historial = new HistorialEstadoEntity();
        ReflectionTestUtils.setField(historial, "id", id);
        historial.setSolicitud(solicitud);
        historial.setEstadoOrigen(EstadoSolicitudEnum.REGISTRADA);
        historial.setEstadoDestino(EstadoSolicitudEnum.EN_EVALUACION);
        historial.setActor(actor);
        historial.setCambiadoEn(cambiadoEn);
        historial.setObservacion(observacion);
        return historial;
    }

    private AsignacionEntity asignacion(SolicitudEntity solicitud, UsuarioEntity tecnico, UsuarioEntity supervisor,
                                        LocalDateTime asignadaEn, LocalDateTime finalizadaEn) {
        AsignacionEntity asignacion = new AsignacionEntity();
        ReflectionTestUtils.setField(asignacion, "id", 9);
        asignacion.setSolicitud(solicitud);
        asignacion.setTecnico(tecnico);
        asignacion.setSupervisor(supervisor);
        asignacion.setAsignadaEn(asignadaEn);
        asignacion.setFinalizadaEn(finalizadaEn);
        return asignacion;
    }

    private void givenHistorySave() {
        when(historialEstadoRepository.save(any(HistorialEstadoEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private SolicitudEntity given(EstadoSolicitudEnum estado) {
        SolicitudEntity solicitud = solicitud(estado);
        when(solicitudRepository.findByIdForUpdate(1)).thenReturn(Optional.of(solicitud));
        return solicitud;
    }

    private SolicitudEntity solicitud(EstadoSolicitudEnum estado) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        solicitud.setCodigo("SOL-2026-000001");
        solicitud.setTitulo("Falla de red");
        solicitud.setDescripcion("Sin conexión");
        solicitud.setUbicacion("Laboratorio 3");
        solicitud.setEstado(estado);
        solicitud.setSolicitante(user(1, RolEnum.SOLICITANTE));
        if (estado == EstadoSolicitudEnum.CERRADA) {
            solicitud.setTipoCierre(TipoCierreEnum.RESUELTA);
        }
        return solicitud;
    }

    private CambiarEstadoRequest request(EstadoSolicitudEnum estado) {
        CambiarEstadoRequest request = new CambiarEstadoRequest();
        request.setEstado(estado);
        return request;
    }

    private ClasificarSolicitudRequest clasificacion() {
        ClasificarSolicitudRequest request = new ClasificarSolicitudRequest();
        request.setCategoriaId(2);
        request.setPrioridadId(3);
        request.setAreaId(4);
        return request;
    }

    private CrearSolicitudRequest createRequest() {
        CrearSolicitudRequest request = new CrearSolicitudRequest();
        request.setTitulo("Falla de red");
        request.setDescripcion("Sin conexión");
        request.setUbicacion("Laboratorio 3");
        return request;
    }

    private CategoriaEntity categoria() {
        CategoriaEntity categoria = new CategoriaEntity();
        ReflectionTestUtils.setField(categoria, "id", 2);
        categoria.setCodigo("REDES");
        categoria.setNombre("Redes");
        return categoria;
    }

    private PrioridadEntity prioridad() {
        PrioridadEntity prioridad = new PrioridadEntity();
        ReflectionTestUtils.setField(prioridad, "id", 3);
        prioridad.setCodigo("ALTA");
        prioridad.setNombre("Alta");
        prioridad.setNivel((byte) 3);
        return prioridad;
    }

    private AreaEntity area() {
        AreaEntity area = new AreaEntity();
        ReflectionTestUtils.setField(area, "id", 4);
        area.setCodigo("SISTEMAS");
        area.setNombre("Sistemas");
        return area;
    }

    private UsuarioEntity user(RolEnum rol) {
        return user(1, rol);
    }

    private UsuarioEntity user(Integer id, RolEnum rol) {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", id);
        user.setNombres("Ana");
        user.setApellidos("Perez");
        user.setCorreo("ana@sigsu.local");
        user.setPasswordHash("$2a$10$hash");
        user.setRol(rol);
        user.setActivo(true);
        return user;
    }
}
