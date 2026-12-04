package com.sigsu.backend.integration;

import com.jayway.jsonpath.JsonPath;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.catalogos.entities.AreaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.sla.dtos.PoliticaPlazoRequest;
import com.sigsu.backend.sla.dtos.PoliticaRequest;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SlaIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("INT-21 el caso de HU-30 vence el martes a las 11:00 con el feriado del lunes")
    void appliesTheHolidayCalendar() throws Exception {
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        setCreatedAt(solicitud, LocalDateTime.of(2026, 6, 26, 21, 0));

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("REGISTRADA"))
                .andExpect(jsonPath("$.limiteRevision").value("2026-06-30T11:00:00-05:00"))
                .andExpect(jsonPath("$.limiteResolucion").value("2026-07-06T16:00:00-05:00"));
    }

    @Test
    @DisplayName("INT-42 y API-32 el detalle y el listado exponen el plazo incumplido")
    void exposesTheOverdueFlag() throws Exception {
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        SolicitudEntity vencida = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        setCreatedAt(vencida, LocalDateTime.now().minusDays(10));
        SolicitudEntity vigente = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);

        mockMvc.perform(get("/api/solicitudes/" + vencida.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plazoIncumplido").value(true));

        mockMvc.perform(get("/api/solicitudes/" + vigente.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plazoIncumplido").value(false));

        mockMvc.perform(get("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].plazoIncumplido").value(false))
                .andExpect(jsonPath("$[1].plazoIncumplido").value(true));
    }

    @Test
    @DisplayName("INT-22 clasificar pasa a EN_EVALUACION y recalcula el límite de resolución")
    void classifiesAndRecalculatesTheDeadline() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        CategoriaEntity categoria = createCategoria();
        AreaEntity area = createArea();
        PrioridadEntity alta = prioridad("ALTA");
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        setCreatedAt(solicitud, LocalDateTime.of(2026, 6, 22, 14, 0));

        mockMvc.perform(put("/api/solicitudes/" + solicitud.getId() + "/clasificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoriaId\":" + categoria.getId() + ",\"prioridadId\":" + alta.getId()
                                + ",\"areaId\":" + area.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_EVALUACION"))
                .andExpect(jsonPath("$.prioridadNombre").value("Alta"))
                .andExpect(jsonPath("$.limiteResolucion").value("2026-06-24T09:00:00-05:00"))
                .andExpect(jsonPath("$.limiteRevision").isNotEmpty());

        assertThat(historialEstadoRepository.findBySolicitudIdOrderByCambiadoEnAsc(solicitud.getId()))
                .hasSize(1);
    }

    @Test
    @DisplayName("INT-23 una política nueva no cambia las solicitudes viejas")
    void newPolicyDoesNotAffectOldRequests() throws Exception {
        UsuarioEntity admin = createUser("admin", RolEnum.ADMINISTRADOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        SolicitudEntity vieja = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);

        MvcResult antes = mockMvc.perform(get("/api/solicitudes/" + vieja.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andReturn();
        String limiteAntes = JsonPath.read(antes.getResponse().getContentAsString(), "$.limiteResolucion");

        mockMvc.perform(post("/api/politicas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(politicaDeUnaHora())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.administradorId").value(admin.getId()));

        SolicitudEntity nueva = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);

        assertThat(jdbcTemplate.queryForObject("SELECT politica_id FROM solicitudes WHERE id = ?",
                Integer.class, vieja.getId())).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT politica_id FROM solicitudes WHERE id = ?",
                Integer.class, nueva.getId())).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject("SELECT calendario_version FROM solicitudes WHERE id = ?",
                Integer.class, vieja.getId())).isEqualTo(1);

        MvcResult despues = mockMvc.perform(get("/api/solicitudes/" + vieja.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andReturn();
        String limiteDespues = JsonPath.read(despues.getResponse().getContentAsString(), "$.limiteResolucion");
        assertThat(limiteDespues).isEqualTo(limiteAntes);

        mockMvc.perform(get("/api/politicas").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2));
    }

    @Test
    @DisplayName("INT-24 el administrador valida una política incompleta con 400")
    void rejectsAnIncompletePolicy() throws Exception {
        UsuarioEntity admin = createUser("admin", RolEnum.ADMINISTRADOR);
        PoliticaRequest request = politicaDeUnaHora();
        request.getPlazos().removeFirst();

        mockMvc.perform(post("/api/politicas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La política debe incluir los cinco plazos de cada prioridad"));
    }

    @Test
    @DisplayName("INT-25 el administrador consulta el calendario y crea versiones")
    void managesTheCalendarVersions() throws Exception {
        UsuarioEntity admin = createUser("admin", RolEnum.ADMINISTRADOR);
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);

        mockMvc.perform(get("/api/feriados").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.feriados.length()").value(15));

        mockMvc.perform(post("/api/feriados")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feriados\":[{\"fecha\":\"2026-06-29\",\"nombre\":\"San Pedro y San Pablo\"},"
                                + "{\"fecha\":\"2026-07-28\",\"nombre\":\"Fiestas Patrias\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.feriados.length()").value(2));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/feriados/2026-06-29")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(3))
                .andExpect(jsonPath("$.feriados.length()").value(1));

        mockMvc.perform(get("/api/feriados").header(HttpHeaders.AUTHORIZATION, bearer(supervisor)))
                .andExpect(status().isForbidden());
    }

    private PoliticaRequest politicaDeUnaHora() {
        PoliticaRequest request = new PoliticaRequest();
        request.setInicioManana(LocalTime.of(8, 0));
        request.setFinManana(LocalTime.of(12, 0));
        request.setInicioTarde(LocalTime.of(13, 0));
        request.setFinTarde(LocalTime.of(17, 0));

        for (PrioridadEntity prioridad : prioridadRepository.findAll()) {
            for (EstadoSolicitudEnum estado : new EstadoSolicitudEnum[]{EstadoSolicitudEnum.REGISTRADA,
                    EstadoSolicitudEnum.EN_EVALUACION, EstadoSolicitudEnum.ASIGNADA,
                    EstadoSolicitudEnum.EN_ATENCION, EstadoSolicitudEnum.RESUELTA}) {
                PoliticaPlazoRequest plazo = new PoliticaPlazoRequest();
                plazo.setPrioridadId(prioridad.getId());
                plazo.setEstado(estado);
                plazo.setHorasHabiles(1);
                request.getPlazos().add(plazo);
            }
        }

        return request;
    }
}
