package com.sigsu.backend.integration;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.catalogos.entities.AreaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.notificaciones.services.NotificacionScheduler;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CalidadIntegrationTest extends IntegrationTestBase {

    @Autowired
    private NotificacionScheduler notificacionScheduler;

    @Test
    @DisplayName("INT-27 una nota baja crea la revisión y el aviso del supervisor")
    void lowRatingCreatesReviewAndNotification() throws Exception {
        Escenario escenario = escenarioResuelto(LocalDateTime.now().minusHours(2));

        mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":2,\"comentario\":\"La atención demoró\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nota").value(2))
                .andExpect(jsonPath("$.historial.length()").value(1));

        assertThat(revisionRepository.findBySolicitudIdOrderByCreadoEnAsc(escenario.solicitud.getId()))
                .hasSize(1);
        assertThat(revisionRepository.findBySolicitudIdOrderByCreadoEnAsc(escenario.solicitud.getId())
                .getFirst().getVenceEn()).isNotNull();
        assertThat(revisionRepository.findBySolicitudIdOrderByCreadoEnAsc(escenario.solicitud.getId())
                .getFirst().getCerradaEn()).isNull();

        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tipoEvento").value("REVISION"))
                .andExpect(jsonPath("$[0].solicitudCodigo").value(escenario.solicitud.getCodigo()))
                .andExpect(jsonPath("$[0].leida").value(false));
    }

    @Test
    @DisplayName("INT-43 y API-33 la calificación expone el autor en su historial")
    void exposesTheRatingAuthor() throws Exception {
        Escenario escenario = escenarioResuelto(LocalDateTime.now().minusHours(2));

        mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":5,\"comentario\":\"Muy bien\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.historial[0].autorId").value(escenario.solicitante.getId()))
                .andExpect(jsonPath("$.historial[0].autorNombre").value("Nombre sol Apellido"));
    }

    @Test
    @DisplayName("INT-39 y API-29 el scheduler avisa al supervisor cuando una revisión vence")
    void notifiesOverdueReviews() throws Exception {
        Escenario escenario = escenarioResuelto(LocalDateTime.now().minusHours(2));
        RevisionEntity revision = new RevisionEntity();
        revision.setSolicitud(escenario.solicitud);
        revision.setCausa("Calificación baja");
        revision.setVenceEn(LocalDateTime.now().minusHours(1));
        revisionRepository.save(revision);

        notificacionScheduler.revisarVencimientos();

        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tipoEvento == 'REVISION_VENCIDA')]").exists())
                .andExpect(jsonPath("$[0].mensaje").value(org.hamcrest.Matchers.containsString("venció")));

        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("INT-28 cada usuario ve solo sus avisos y no puede marcar los ajenos")
    void notificationsArePrivate() throws Exception {
        Escenario escenario = escenarioResuelto(LocalDateTime.now().minusHours(2));
        UsuarioEntity otro = createUser("otro", RolEnum.SOLICITANTE);

        mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":1}"))
                .andExpect(status().isCreated());

        String notificaciones = mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Integer id = com.jayway.jsonpath.JsonPath.read(notificaciones, "$[0].id");

        mockMvc.perform(put("/api/notificaciones/" + id + "/leida")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/notificaciones/" + id + "/leida")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leida").value(true));

        mockMvc.perform(get("/api/notificaciones").header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("INT-29 editar la nota agrega una fila y conserva la revisión abierta")
    void editingTheRatingKeepsOneOpenReview() throws Exception {
        Escenario escenario = escenarioResuelto(LocalDateTime.now().minusHours(2));

        mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":2}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":1,\"comentario\":\"Sigue igual\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nota").value(1))
                .andExpect(jsonPath("$.historial.length()").value(2));

        assertThat(revisionRepository.findBySolicitudIdOrderByCreadoEnAsc(escenario.solicitud.getId()))
                .hasSize(1);
    }

    @Test
    @DisplayName("INT-30 rechaza calificar fuera del plazo o una duplicada")
    void rejectsOutOfWindowAndDuplicates() throws Exception {
        Escenario vencido = escenarioResuelto(LocalDateTime.now().minusHours(200));

        mockMvc.perform(post("/api/solicitudes/" + vencido.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vencido.solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":5}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("El plazo de 168 horas para calificar ya venció"));

        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        SolicitudEntity duplicada = createSolicitud(solicitante, EstadoSolicitudEnum.CERRADA);
        SolicitudEntity principal = createSolicitud(solicitante, EstadoSolicitudEnum.RESUELTA);
        setCreatedAt(duplicada, LocalDateTime.now().minusHours(3));
        setResueltaEn(duplicada, LocalDateTime.now().minusHours(1));
        setCerradaEn(duplicada, LocalDateTime.now().minusHours(1));
        jdbcTemplate.update("UPDATE solicitudes SET tipo_cierre = 'DUPLICADA', solicitud_principal_id = ? "
                + "WHERE id = ?", principal.getId(), duplicada.getId());
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(post("/api/solicitudes/" + duplicada.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":5}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Las solicitudes duplicadas no se pueden calificar"));
    }

    @Test
    @DisplayName("INT-31 el técnico no consulta la calificación")
    void technicianCannotReadTheRating() throws Exception {
        Escenario escenario = escenarioResuelto(LocalDateTime.now().minusHours(2));

        mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nota\":5}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/solicitudes/" + escenario.solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.tecnico)))
                .andExpect(status().isForbidden());
    }

    private Escenario escenarioResuelto(LocalDateTime resueltaEn) {
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity tecnico = createUser("tec", RolEnum.TECNICO);
        CategoriaEntity categoria = createCategoria();
        PrioridadEntity prioridad = prioridad("MEDIA");
        AreaEntity area = createArea();
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.RESUELTA);
        solicitud.setTitulo("Solicitud resuelta");
        solicitud.setCategoria(categoria);
        solicitud.setPrioridad(prioridad);
        solicitud.setArea(area);
        solicitud.setSolucion("Se reinició el servicio");
        solicitudRepository.save(solicitud);
        setCreatedAt(solicitud, resueltaEn.minusHours(3));
        setResueltaEn(solicitud, resueltaEn);
        SolicitudEntity fresca = solicitudRepository.findById(solicitud.getId()).orElseThrow();
        assign(fresca, tecnico, supervisor, null);

        return new Escenario(solicitante, supervisor, tecnico, fresca);
    }

    private record Escenario(UsuarioEntity solicitante, UsuarioEntity supervisor, UsuarioEntity tecnico,
                             SolicitudEntity solicitud) {
    }
}
