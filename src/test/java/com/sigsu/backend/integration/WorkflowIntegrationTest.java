package com.sigsu.backend.integration;

import com.jayway.jsonpath.JsonPath;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.catalogos.entities.AreaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WorkflowIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("INT-32 aprobar la reapertura conserva solución y técnico y vuelve a EN_ATENCION")
    void approvesReopening() throws Exception {
        Escenario escenario = escenarioResuelto();

        MvcResult request = mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/reaperturas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn();
        Integer reaperturaId = JsonPath.read(request.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/solicitudes/" + escenario.solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reaperturaPendiente").value(true))
                .andExpect(jsonPath("$.reaperturaId").value(reaperturaId));

        mockMvc.perform(get("/api/solicitudes?reaperturaPendiente=true")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(escenario.solicitud.getId()))
                .andExpect(jsonPath("$[0].reaperturaId").value(reaperturaId));

        mockMvc.perform(put("/api/solicitudes/" + escenario.solicitud.getId() + "/reaperturas/" + reaperturaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APROBAR\",\"motivo\":\"El problema persiste\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"))
                .andExpect(jsonPath("$.solucionAnterior").value("Solución anterior"))
                .andExpect(jsonPath("$.tecnicoAnteriorId").value(escenario.tecnico.getId()));

        mockMvc.perform(get("/api/solicitudes/" + escenario.solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_ATENCION"))
                .andExpect(jsonPath("$.solucion").doesNotExist())
                .andExpect(jsonPath("$.resueltaEn").doesNotExist())
                .andExpect(jsonPath("$.reaperturaPendiente").value(false))
                .andExpect(jsonPath("$.reaperturaId").doesNotExist())
                .andExpect(jsonPath("$.responsableId").value(escenario.tecnico.getId()));

        mockMvc.perform(put("/api/solicitudes/" + escenario.solicitud.getId() + "/estado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.tecnico))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"RESUELTA\",\"solucion\":\"Se reemplazó la pieza\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RESUELTA"))
                .andExpect(jsonPath("$.solucion").value("Se reemplazó la pieza"))
                .andExpect(jsonPath("$.resueltaEn").isNotEmpty());
    }

    @Test
    @DisplayName("INT-33 rechazar la reapertura mantiene RESUELTA y permite cerrar")
    void rejectsReopeningAndAllowsClosing() throws Exception {
        Escenario escenario = escenarioResuelto();

        MvcResult request = mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/reaperturas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante)))
                .andExpect(status().isCreated())
                .andReturn();
        Integer reaperturaId = JsonPath.read(request.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(put("/api/solicitudes/" + escenario.solicitud.getId() + "/reaperturas/" + reaperturaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"RECHAZAR\",\"motivo\":\"La solución es suficiente\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"));

        mockMvc.perform(get("/api/solicitudes/" + escenario.solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RESUELTA"))
                .andExpect(jsonPath("$.reaperturaPendiente").value(false))
                .andExpect(jsonPath("$.reaperturaId").doesNotExist());

        mockMvc.perform(put("/api/solicitudes/" + escenario.solicitud.getId() + "/estado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CERRADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.tipoCierre").value("RESUELTA"));
    }

    @Test
    @DisplayName("INT-34 el cierre se bloquea con una reapertura pendiente")
    void blocksClosingWithPendingReopening() throws Exception {
        Escenario escenario = escenarioResuelto();

        mockMvc.perform(post("/api/solicitudes/" + escenario.solicitud.getId() + "/reaperturas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.solicitante)))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/solicitudes/" + escenario.solicitud.getId() + "/estado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(escenario.supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CERRADA\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message")
                        .value("Decida la reapertura pendiente antes de cerrar"));
    }

    @Test
    @DisplayName("INT-38 y API-28 rechazan una decisión de reapertura fuera de la ventana")
    void rejectsReopeningDecisionAfterTheWindow() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.RESUELTA);
        setCreatedAt(solicitud, LocalDateTime.now().minusDays(20));
        setResueltaEn(solicitud, LocalDateTime.now().minusDays(10));

        MvcResult request = mockMvc.perform(post("/api/solicitudes/" + solicitud.getId() + "/reaperturas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isCreated())
                .andReturn();
        Integer reaperturaId = JsonPath.read(request.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(put("/api/solicitudes/" + solicitud.getId() + "/reaperturas/" + reaperturaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APROBAR\",\"motivo\":\"Procede\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("El plazo para decidir la reapertura ya venció"));
    }

    @Test
    @DisplayName("INT-40 y API-30 el historial incluye las asignaciones y sus datos")
    void includesAssignmentsInTheHistory() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        UsuarioEntity techOne = createUser("tec1", RolEnum.TECNICO);
        UsuarioEntity techTwo = createUser("tec2", RolEnum.TECNICO);
        CategoriaEntity categoria = createCategoria();
        PrioridadEntity prioridad = prioridad("MEDIA");
        AreaEntity area = createArea();
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.EN_EVALUACION);
        solicitud.setCategoria(categoria);
        solicitud.setPrioridad(prioridad);
        solicitud.setArea(area);
        solicitudRepository.save(solicitud);

        mockMvc.perform(post("/api/solicitudes/" + solicitud.getId() + "/asignaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tecnicoId\":" + techOne.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/solicitudes/" + solicitud.getId() + "/asignaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tecnicoId\":" + techTwo.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId() + "/historial")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tipo == 'ASIGNACION')].tecnicoId")
                        .value(org.hamcrest.Matchers.containsInAnyOrder(techOne.getId(), techTwo.getId())))
                .andExpect(jsonPath("$[?(@.tipo == 'ESTADO')]").exists());
    }

    @Test
    @DisplayName("INT-35 la reasignación conserva el estado y el plazo de resolución")
    void reassignmentKeepsStateAndDeadline() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        UsuarioEntity techOne = createUser("tec1", RolEnum.TECNICO);
        UsuarioEntity techTwo = createUser("tec2", RolEnum.TECNICO);
        CategoriaEntity categoria = createCategoria();
        PrioridadEntity prioridad = prioridad("MEDIA");
        AreaEntity area = createArea();
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.EN_ATENCION);
        solicitud.setCategoria(categoria);
        solicitud.setPrioridad(prioridad);
        solicitud.setArea(area);
        solicitudRepository.save(solicitud);
        assign(solicitud, techOne, supervisor, null);

        MvcResult antes = mockMvc.perform(get("/api/solicitudes/" + solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responsableId").value(techOne.getId()))
                .andReturn();
        String limiteAntes = JsonPath.read(antes.getResponse().getContentAsString(), "$.limiteResolucion");

        mockMvc.perform(post("/api/solicitudes/" + solicitud.getId() + "/asignaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tecnicoId\":" + techTwo.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tecnicoId").value(techTwo.getId()))
                .andExpect(jsonPath("$.supervisorId").value(supervisor.getId()));

        MvcResult despues = mockMvc.perform(get("/api/solicitudes/" + solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_ATENCION"))
                .andExpect(jsonPath("$.responsableId").value(techTwo.getId()))
                .andReturn();
        String limiteDespues = JsonPath.read(despues.getResponse().getContentAsString(), "$.limiteResolucion");

        assertThat(limiteDespues).isEqualTo(limiteAntes);
        assertThat(asignacionRepository.findBySolicitudIdInAndFinalizadaEnIsNull(
                java.util.List.of(solicitud.getId()))).hasSize(1);
    }

    @Test
    @DisplayName("INT-44 confirma una duplicada con distinta redacción y la misma categoría")
    void confirmsDuplicateWithDifferentWording() throws Exception {
        UsuarioEntity supervisor = createUser("sup-dup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol-dup", RolEnum.SOLICITANTE);
        CategoriaEntity categoria = createCategoria();
        PrioridadEntity prioridad = prioridad("MEDIA");
        AreaEntity area = createArea();

        SolicitudEntity principal = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        principal.setTitulo("Proyector no enciende en salon 205");
        principal.setUbicacion("Salon 205");
        principal.setCategoria(categoria);
        principal.setPrioridad(prioridad);
        principal.setArea(area);
        solicitudRepository.save(principal);

        SolicitudEntity duplicada = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        duplicada.setTitulo("El proyector del 205 no da imagen");
        duplicada.setUbicacion("Salon 205");
        duplicada.setCategoria(categoria);
        duplicada.setPrioridad(prioridad);
        duplicada.setArea(area);
        solicitudRepository.save(duplicada);

        mockMvc.perform(put("/api/solicitudes/" + duplicada.getId() + "/duplicado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitudPrincipalId\":" + principal.getId()
                                + ",\"motivo\":\"Mismo proyector y misma aula\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.tipoCierre").value("DUPLICADA"))
                .andExpect(jsonPath("$.solicitudPrincipalId").value(principal.getId()));
    }

    @Test
    @DisplayName("INT-45 el aviso de cambio de estado incluye el estado nuevo")
    void notificationIncludesTheNewState() throws Exception {
        UsuarioEntity supervisor = createUser("sup-not", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol-not", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);

        mockMvc.perform(put("/api/solicitudes/" + solicitud.getId() + "/estado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_EVALUACION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_EVALUACION"));

        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipoEvento").value("CAMBIO_ESTADO"))
                .andExpect(jsonPath("$[0].mensaje")
                        .value("La solicitud " + solicitud.getCodigo() + " pasó a En evaluación"));
    }

    @Test
    @DisplayName("INT-36 el supervisor confirma la duplicada y el dashboard la excluye")
    void confirmsDuplicateAndExcludesIt() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        SolicitudEntity principal = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        principal.setTitulo("Falla de red");
        principal.setUbicacion("Laboratorio 3");
        solicitudRepository.save(principal);
        SolicitudEntity duplicada = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        duplicada.setTitulo("Falla de red");
        duplicada.setUbicacion("Laboratorio 3");
        solicitudRepository.save(duplicada);

        mockMvc.perform(put("/api/solicitudes/" + duplicada.getId() + "/duplicado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitudPrincipalId\":" + principal.getId() + ",\"motivo\":\"Mismo reporte\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.tipoCierre").value("DUPLICADA"))
                .andExpect(jsonPath("$.solicitudPrincipalId").value(principal.getId()))
                .andExpect(jsonPath("$.solicitudPrincipalCodigo").value(principal.getCodigo()));

        mockMvc.perform(get("/api/dashboard").header(HttpHeaders.AUTHORIZATION, bearer(supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.duplicadas").value(1));

        assertThat(historialEstadoRepository.findBySolicitudIdOrderByCambiadoEnAsc(duplicada.getId())).hasSize(1);
    }

    @Test
    @DisplayName("INT-37 rechaza la autorreferencia y una principal de otro solicitante")
    void rejectsInvalidDuplicatePrincipal() throws Exception {
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        UsuarioEntity owner = createUser("sol", RolEnum.SOLICITANTE);
        UsuarioEntity other = createUser("other", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = createSolicitud(owner, EstadoSolicitudEnum.REGISTRADA);
        SolicitudEntity ajena = createSolicitud(other, EstadoSolicitudEnum.REGISTRADA);

        mockMvc.perform(put("/api/solicitudes/" + solicitud.getId() + "/duplicado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitudPrincipalId\":" + solicitud.getId() + ",\"motivo\":\"Mismo reporte\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("La solicitud no puede ser su propia principal"));

        mockMvc.perform(put("/api/solicitudes/" + solicitud.getId() + "/duplicado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitudPrincipalId\":" + ajena.getId() + ",\"motivo\":\"Mismo reporte\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message")
                        .value("La solicitud principal debe pertenecer al mismo solicitante"));
    }

    private Escenario escenarioResuelto() {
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
        solicitud.setSolucion("Solución anterior");
        solicitudRepository.save(solicitud);
        setCreatedAt(solicitud, LocalDateTime.now().minusHours(4));
        setResueltaEn(solicitud, LocalDateTime.now().minusHours(1));
        SolicitudEntity fresca = solicitudRepository.findById(solicitud.getId()).orElseThrow();
        assign(fresca, tecnico, supervisor, null);

        return new Escenario(solicitante, supervisor, tecnico, fresca);
    }

    private record Escenario(UsuarioEntity solicitante, UsuarioEntity supervisor, UsuarioEntity tecnico,
                             SolicitudEntity solicitud) {
    }
}
