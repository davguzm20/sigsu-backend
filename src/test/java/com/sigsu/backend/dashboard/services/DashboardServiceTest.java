package com.sigsu.backend.dashboard.services;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.calificaciones.repositories.CalificacionRepository;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.dashboard.dtos.CalificacionResponsableResponse;
import com.sigsu.backend.dashboard.dtos.DashboardResponse;
import com.sigsu.backend.dashboard.dtos.IndicadorResponse;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private AsignacionRepository asignacionRepository;

    @Mock
    private CalificacionRepository calificacionRepository;

    @Mock
    private SlaService slaService;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    @DisplayName("UT-DSH-01 devuelve todo en cero sin solicitudes")
    void returnsZerosWithoutRequests() {
        when(solicitudRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of());

        DashboardResponse response = dashboardService.build(null, null, null, null);

        assertThat(response.getTotal()).isZero();
        assertThat(response.getPendientes()).isZero();
        assertThat(response.getAtendidas()).isZero();
        assertThat(response.getVencidas()).isZero();
        assertThat(response.getDuplicadas()).isZero();
        assertThat(response.getPorcentajeResuelto()).isZero();
        assertThat(response.getTiempoPromedioAtencionHoras()).isZero();
        assertThat(response.getCalificacionPromedio()).isNull();
        assertThat(response.getTotalCalificaciones()).isZero();
        assertThat(response.getTotalAtendidas()).isZero();
        assertThat(response.getTotalCalificadas()).isZero();
        assertThat(response.getPorcentajeParticipacion()).isNull();
        assertThat(response.getCalificacionPorResponsable()).isEmpty();
    }

    @Test
    @DisplayName("UT-DSH-02 pendientes y atendidas siguen la definición de la ERS")
    void countsPendingAndAttended() {
        SolicitudEntity resolved = solicitud(1, EstadoSolicitudEnum.RESUELTA);
        SolicitudEntity closed = solicitud(2, EstadoSolicitudEnum.CERRADA);
        closed.setTipoCierre(TipoCierreEnum.RESUELTA);
        SolicitudEntity duplicate = solicitud(3, EstadoSolicitudEnum.CERRADA);
        duplicate.setTipoCierre(TipoCierreEnum.DUPLICADA);

        when(solicitudRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                solicitud(4, EstadoSolicitudEnum.REGISTRADA),
                solicitud(5, EstadoSolicitudEnum.EN_EVALUACION),
                solicitud(6, EstadoSolicitudEnum.ASIGNADA),
                solicitud(7, EstadoSolicitudEnum.EN_ATENCION),
                resolved,
                closed,
                duplicate));

        DashboardResponse response = dashboardService.build(null, null, null, null);

        assertThat(response.getTotal()).isEqualTo(6);
        assertThat(response.getPendientes()).isEqualTo(4);
        assertThat(response.getAtendidas()).isEqualTo(2);
        assertThat(response.getDuplicadas()).isEqualTo(1);
        assertThat(response.getTotalAtendidas()).isEqualTo(2);
        assertThat(response.getPorcentajeResuelto()).isEqualTo(33.3);
    }

    @Test
    @DisplayName("UT-DSH-03 usa el vencimiento calculado y excluye duplicadas")
    void countsCalculatedOverdueRequests() {
        SolicitudEntity open = solicitud(1, EstadoSolicitudEnum.EN_ATENCION);
        SolicitudEntity duplicate = solicitud(2, EstadoSolicitudEnum.CERRADA);
        duplicate.setTipoCierre(TipoCierreEnum.DUPLICADA);
        when(solicitudRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(open, duplicate));
        when(slaService.vencida(open)).thenReturn(true);

        DashboardResponse response = dashboardService.build(null, null, null, null);

        assertThat(response.getVencidas()).isEqualTo(1);
        assertThat(response.getDuplicadas()).isEqualTo(1);
    }

    @Test
    @DisplayName("UT-DSH-04 promedia la atención en horas hábiles")
    void averagesBusinessHours() {
        SolicitudEntity first = solicitud(1, EstadoSolicitudEnum.RESUELTA);
        first.setResueltaEn(LocalDateTime.now());
        SolicitudEntity second = solicitud(2, EstadoSolicitudEnum.CERRADA);
        second.setTipoCierre(TipoCierreEnum.RESUELTA);
        second.setResueltaEn(LocalDateTime.now());
        when(solicitudRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(first, second));
        when(slaService.horasHabilesTranscurridas(first)).thenReturn(3.0);
        when(slaService.horasHabilesTranscurridas(second)).thenReturn(5.0);

        DashboardResponse response = dashboardService.build(null, null, null, null);

        assertThat(response.getTiempoPromedioAtencionHoras()).isEqualTo(4.0);
    }

    @Test
    @DisplayName("UT-DSH-05 calcula promedio, total y participación de las calificaciones")
    void calculatesQualityIndicators() {
        SolicitudEntity first = solicitud(1, EstadoSolicitudEnum.RESUELTA);
        SolicitudEntity second = solicitud(2, EstadoSolicitudEnum.CERRADA);
        second.setTipoCierre(TipoCierreEnum.RESUELTA);
        UsuarioEntity ana = tecnico(10, "Ana", "Perez");

        when(solicitudRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(first, second));
        when(asignacionRepository.findBySolicitudIdInAndFinalizadaEnIsNull(anyList()))
                .thenReturn(List.of(asignacion(first, ana), asignacion(second, ana)));
        when(calificacionRepository.findBySolicitudIdInOrderByCreadoEnAscIdAsc(anyList()))
                .thenReturn(List.of(calificacion(first, (byte) 5), calificacion(second, (byte) 3)));

        DashboardResponse response = dashboardService.build(null, null, null, null);

        assertThat(response.getCalificacionPromedio()).isEqualTo(4.0);
        assertThat(response.getTotalCalificaciones()).isEqualTo(2);
        assertThat(response.getTotalCalificadas()).isEqualTo(2);
        assertThat(response.getPorcentajeParticipacion()).isEqualTo(100.0);
        assertThat(response.getCalificacionPorResponsable())
                .extracting(CalificacionResponsableResponse::getTecnicoId,
                        CalificacionResponsableResponse::getTotalCalificaciones,
                        CalificacionResponsableResponse::getPromedio)
                .containsExactly(tuple(10, 2L, 4.0));
    }

    @Test
    @DisplayName("UT-DSH-06 agrupa por categoría, prioridad y responsable sin duplicadas")
    void groupsByCategoryPriorityAndResponsible() {
        CategoriaEntity redes = categoria(1, "Redes");
        CategoriaEntity soporte = categoria(2, "Soporte");
        PrioridadEntity alta = prioridad(1, "Alta", 3);
        PrioridadEntity media = prioridad(2, "Media", 2);
        UsuarioEntity ana = tecnico(10, "Ana", "Perez");
        UsuarioEntity luis = tecnico(11, "Luis", "Gomez");

        SolicitudEntity first = solicitud(1, EstadoSolicitudEnum.REGISTRADA);
        first.setCategoria(redes);
        first.setPrioridad(alta);
        SolicitudEntity second = solicitud(2, EstadoSolicitudEnum.REGISTRADA);
        second.setCategoria(redes);
        second.setPrioridad(alta);
        SolicitudEntity third = solicitud(3, EstadoSolicitudEnum.REGISTRADA);
        third.setCategoria(soporte);
        third.setPrioridad(media);
        SolicitudEntity duplicate = solicitud(4, EstadoSolicitudEnum.CERRADA);
        duplicate.setCategoria(soporte);
        duplicate.setPrioridad(media);
        duplicate.setTipoCierre(TipoCierreEnum.DUPLICADA);

        when(solicitudRepository.findAll(anySpecification(), any(Sort.class)))
                .thenReturn(List.of(first, second, third, duplicate));
        when(asignacionRepository.findBySolicitudIdInAndFinalizadaEnIsNull(anyList())).thenReturn(List.of(
                asignacion(first, ana), asignacion(second, ana), asignacion(third, luis)));

        DashboardResponse response = dashboardService.build(null, null, null, null);

        assertThat(response.getTotal()).isEqualTo(3);
        assertThat(response.getDuplicadas()).isEqualTo(1);
        assertThat(response.getPorCategoria())
                .extracting(IndicadorResponse::getNombre, IndicadorResponse::getTotal)
                .containsExactly(tuple("Redes", 2L), tuple("Soporte", 1L));
        assertThat(response.getPorPrioridad())
                .extracting(IndicadorResponse::getNombre, IndicadorResponse::getTotal)
                .containsExactly(tuple("Alta", 2L), tuple("Media", 1L));
        assertThat(response.getPorResponsable())
                .extracting(IndicadorResponse::getNombre, IndicadorResponse::getTotal)
                .containsExactly(tuple("Ana Perez", 2L), tuple("Luis Gomez", 1L));
    }

    private Specification<SolicitudEntity> anySpecification() {
        return any();
    }

    private SolicitudEntity solicitud(Integer id, EstadoSolicitudEnum estado) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", id);
        solicitud.setCodigo("SOL-2026-00000" + id);
        solicitud.setTitulo("Solicitud " + id);
        solicitud.setDescripcion("Descripción");
        solicitud.setUbicacion("Ubicación");
        solicitud.setEstado(estado);
        return solicitud;
    }

    private CategoriaEntity categoria(Integer id, String nombre) {
        CategoriaEntity categoria = new CategoriaEntity();
        ReflectionTestUtils.setField(categoria, "id", id);
        categoria.setCodigo("CAT-" + id);
        categoria.setNombre(nombre);
        return categoria;
    }

    private PrioridadEntity prioridad(Integer id, String nombre, int nivel) {
        PrioridadEntity prioridad = new PrioridadEntity();
        ReflectionTestUtils.setField(prioridad, "id", id);
        prioridad.setCodigo("PRI-" + id);
        prioridad.setNombre(nombre);
        prioridad.setNivel((byte) nivel);
        return prioridad;
    }

    private UsuarioEntity tecnico(Integer id, String nombres, String apellidos) {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", id);
        user.setNombres(nombres);
        user.setApellidos(apellidos);
        user.setCorreo(nombres.toLowerCase() + "@sigsu.local");
        user.setPasswordHash("$2a$10$hash");
        user.setRol(RolEnum.TECNICO);
        user.setActivo(true);
        return user;
    }

    private AsignacionEntity asignacion(SolicitudEntity solicitud, UsuarioEntity tecnico) {
        AsignacionEntity asignacion = new AsignacionEntity();
        asignacion.setSolicitud(solicitud);
        asignacion.setTecnico(tecnico);
        asignacion.setSupervisor(tecnico);
        asignacion.setAsignadaEn(LocalDateTime.now());
        return asignacion;
    }

    private CalificacionEntity calificacion(SolicitudEntity solicitud, byte nota) {
        CalificacionEntity calificacion = new CalificacionEntity();
        calificacion.setSolicitud(solicitud);
        calificacion.setNota(nota);
        return calificacion;
    }
}
