package com.sigsu.backend.integration;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(DashboardIntegrationTest.FixedClockConfig.class)
class DashboardIntegrationTest extends IntegrationTestBase {

    /**
     * La prueba usa fechas de noviembre de 2026. El reloj fijo evita que el paso del
     * tiempo real convierta una solicitud resuelta en una solicitud vencida.
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-11-27T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Test
    @DisplayName("INT-08 el dashboard aplica las definiciones de la ERS y excluye duplicadas")
    void returnsTheQualityIndicators() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        UsuarioEntity techOne = createUser("tec1", RolEnum.TECNICO);
        UsuarioEntity techTwo = createUser("tec2", RolEnum.TECNICO);
        CategoriaEntity categoryA = createCategoria();
        CategoriaEntity categoryB = createCategoria();
        PrioridadEntity high = prioridad("ALTA");
        PrioridadEntity medium = prioridad("MEDIA");
        LocalDateTime base = LocalDateTime.of(2026, 11, 26, 14, 0);

        SolicitudEntity resolved = createSolicitud(solicitante, EstadoSolicitudEnum.RESUELTA);
        resolved.setCategoria(categoryA);
        resolved.setPrioridad(high);
        solicitudRepository.save(resolved);
        assign(resolved, techOne, supervisor, null);
        setCreatedAt(resolved, base);
        setResueltaEn(resolved, base.plusHours(4));

        SolicitudEntity closed = createSolicitud(solicitante, EstadoSolicitudEnum.CERRADA);
        closed.setCategoria(categoryA);
        closed.setPrioridad(high);
        closed.setCerradaEn(base.plusHours(7));
        solicitudRepository.save(closed);
        assign(closed, techOne, supervisor, null);
        setCreatedAt(closed, base);
        setResueltaEn(closed, base.plusHours(6));

        SolicitudEntity inProgress = createSolicitud(solicitante, EstadoSolicitudEnum.EN_ATENCION);
        inProgress.setCategoria(categoryB);
        inProgress.setPrioridad(medium);
        solicitudRepository.save(inProgress);
        assign(inProgress, techTwo, supervisor, null);
        setCreatedAt(inProgress, LocalDateTime.of(2026, 1, 5, 14, 0));

        SolicitudEntity registered = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        registered.setCategoria(categoryB);
        registered.setPrioridad(medium);
        solicitudRepository.save(registered);
        setCreatedAt(registered, Tiempo.ahoraUtc().minusMinutes(10));

        SolicitudEntity duplicate = createSolicitud(solicitante, EstadoSolicitudEnum.CERRADA);
        duplicate.setCategoria(categoryA);
        duplicate.setPrioridad(high);
        duplicate.setTipoCierre(TipoCierreEnum.DUPLICADA);
        duplicate.setSolicitudPrincipal(solicitudRepository.findById(resolved.getId()).orElseThrow());
        solicitudRepository.save(duplicate);

        calificacionRepository.save(calificacion(resolved, (byte) 5));
        calificacionRepository.save(calificacion(closed, (byte) 3));

        mockMvc.perform(get("/api/dashboard").header(HttpHeaders.AUTHORIZATION, bearer(supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.pendientes").value(2))
                .andExpect(jsonPath("$.atendidas").value(2))
                .andExpect(jsonPath("$.vencidas").value(1))
                .andExpect(jsonPath("$.porcentajeResuelto").value(50.0))
                .andExpect(jsonPath("$.tiempoPromedioAtencionHoras").value(4.0))
                .andExpect(jsonPath("$.calificacionPromedio").value(4.0))
                .andExpect(jsonPath("$.totalCalificaciones").value(2))
                .andExpect(jsonPath("$.totalAtendidas").value(2))
                .andExpect(jsonPath("$.totalCalificadas").value(2))
                .andExpect(jsonPath("$.porcentajeParticipacion").value(100.0))
                .andExpect(jsonPath("$.calificacionPorResponsable.length()").value(1))
                .andExpect(jsonPath("$.calificacionPorResponsable[0].tecnicoId").value(techOne.getId()))
                .andExpect(jsonPath("$.calificacionPorResponsable[0].totalCalificaciones").value(2))
                .andExpect(jsonPath("$.calificacionPorResponsable[0].promedio").value(4.0))
                .andExpect(jsonPath("$.porCategoria.length()").value(2))
                .andExpect(jsonPath("$.porPrioridad.length()").value(2))
                .andExpect(jsonPath("$.porResponsable.length()").value(2))
                .andExpect(jsonPath("$.porResponsable[0].total").value(2));
    }

    @Test
    @DisplayName("INT-26 sin calificaciones el promedio es null y la participación es cero")
    void returnsNullAverageWithoutRatings() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);

        mockMvc.perform(get("/api/dashboard").header(HttpHeaders.AUTHORIZATION, bearer(supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCalificaciones").value(0))
                .andExpect(jsonPath("$.calificacionPromedio").doesNotExist())
                .andExpect(jsonPath("$.totalAtendidas").value(0))
                .andExpect(jsonPath("$.porcentajeParticipacion").doesNotExist());
    }

    private CalificacionEntity calificacion(SolicitudEntity solicitud, byte nota) {
        CalificacionEntity calificacion = new CalificacionEntity();
        calificacion.setSolicitud(solicitud);
        calificacion.setNota(nota);
        return calificacion;
    }
}
