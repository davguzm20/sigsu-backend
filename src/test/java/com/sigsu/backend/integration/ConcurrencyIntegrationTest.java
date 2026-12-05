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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcurrencyIntegrationTest extends IntegrationTestBase {

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("FUN-31 dos registros idénticos simultáneos dejan una sola solicitud")
    void serializesDuplicateRegistration() throws Exception {
        UsuarioEntity solicitante = createUser("conc-reg", RolEnum.SOLICITANTE);
        String body = "{\"titulo\":\"Falla concurrente\",\"descripcion\":\"Prueba\","
                + "\"ubicacion\":\"Laboratorio 9\"}";

        List<Integer> estados = ejecutarEnParalelo(
                () -> postSolicitud(solicitante, body),
                () -> postSolicitud(solicitante, body));

        assertThat(estados).containsExactlyInAnyOrder(201, 409);
        assertThat(solicitudRepository.findAll().stream()
                .filter(solicitud -> "Falla concurrente".equals(solicitud.getTitulo()))
                .count()).isEqualTo(1);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("FUN-32 dos asignaciones simultáneas dejan una sola asignación activa")
    void serializesAssignments() throws Exception {
        UsuarioEntity supervisor = createUser("conc-sup", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("conc-sol", RolEnum.SOLICITANTE);
        UsuarioEntity techOne = createUser("conc-tec1", RolEnum.TECNICO);
        UsuarioEntity techTwo = createUser("conc-tec2", RolEnum.TECNICO);
        CategoriaEntity categoria = createCategoria();
        PrioridadEntity prioridad = prioridad("MEDIA");
        AreaEntity area = createArea();
        SolicitudEntity solicitud = solicitud(solicitante, EstadoSolicitudEnum.EN_EVALUACION);
        solicitud.setCategoria(categoria);
        solicitud.setPrioridad(prioridad);
        solicitud.setArea(area);
        solicitudRepository.save(solicitud);

        List<Integer> estados = ejecutarEnParalelo(
                () -> postAsignacion(supervisor, solicitud.getId(), techOne.getId()),
                () -> postAsignacion(supervisor, solicitud.getId(), techTwo.getId()));

        assertThat(estados).allMatch(estado -> estado == 201 || estado == 409 || estado == 422);
        assertThat(asignacionRepository.findBySolicitudIdInAndFinalizadaEnIsNull(List.of(solicitud.getId())))
                .hasSize(1);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("FUN-33 dos decisiones simultáneas dejan una sola reapertura decidida")
    void serializesReopeningDecisions() throws Exception {
        UsuarioEntity supervisor = createUser("conc-sup2", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("conc-sol2", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = solicitud(solicitante, EstadoSolicitudEnum.RESUELTA);
        jdbcTemplate.update("UPDATE solicitudes SET creado_en = ?, resuelta_en = ? WHERE id = ?",
                Timestamp.valueOf(LocalDateTime.now().minusHours(2)),
                Timestamp.valueOf(LocalDateTime.now().minusMinutes(30)), solicitud.getId());

        MvcResult peticion = mockMvc.perform(post("/api/solicitudes/" + solicitud.getId() + "/reaperturas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andReturn();
        assertThat(peticion.getResponse().getStatus()).isEqualTo(201);
        Integer reaperturaId = JsonPath.read(peticion.getResponse().getContentAsString(), "$.id");

        List<Integer> estados = ejecutarEnParalelo(
                () -> putDecisionReapertura(supervisor, solicitud.getId(), reaperturaId),
                () -> putDecisionReapertura(supervisor, solicitud.getId(), reaperturaId));

        assertThat(estados).containsExactlyInAnyOrder(200, 422);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("FUN-34 dos confirmaciones simultáneas cierran una sola duplicada")
    void serializesDuplicateConfirmations() throws Exception {
        UsuarioEntity supervisor = createUser("conc-sup3", RolEnum.SUPERVISOR);
        UsuarioEntity solicitante = createUser("conc-sol3", RolEnum.SOLICITANTE);
        SolicitudEntity principal = solicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        principal.setTitulo("Falla concurrente duplicada");
        principal.setUbicacion("Laboratorio 10");
        solicitudRepository.save(principal);
        SolicitudEntity duplicada = solicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);
        duplicada.setTitulo("Falla concurrente duplicada");
        duplicada.setUbicacion("Laboratorio 10");
        solicitudRepository.save(duplicada);

        String body = "{\"solicitudPrincipalId\":" + principal.getId() + ",\"motivo\":\"Mismo reporte\"}";
        List<Integer> estados = ejecutarEnParalelo(
                () -> putDuplicado(supervisor, duplicada.getId(), body),
                () -> putDuplicado(supervisor, duplicada.getId(), body));

        assertThat(estados).containsExactlyInAnyOrder(200, 422);
    }

    private int postSolicitud(UsuarioEntity user, String body) throws Exception {
        return mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn().getResponse().getStatus();
    }

    private int postAsignacion(UsuarioEntity supervisor, Integer solicitudId, Integer tecnicoId) throws Exception {
        return mockMvc.perform(post("/api/solicitudes/" + solicitudId + "/asignaciones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tecnicoId\":" + tecnicoId + "}"))
                .andReturn().getResponse().getStatus();
    }

    private int putDecisionReapertura(UsuarioEntity supervisor, Integer solicitudId, Integer reaperturaId)
            throws Exception {
        return mockMvc.perform(put("/api/solicitudes/" + solicitudId + "/reaperturas/" + reaperturaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APROBAR\",\"motivo\":\"Procede\"}"))
                .andReturn().getResponse().getStatus();
    }

    private int putDuplicado(UsuarioEntity supervisor, Integer solicitudId, String body) throws Exception {
        return mockMvc.perform(put("/api/solicitudes/" + solicitudId + "/duplicado")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn().getResponse().getStatus();
    }

    private SolicitudEntity solicitud(UsuarioEntity solicitante, EstadoSolicitudEnum estado) {
        SolicitudEntity solicitud = new SolicitudEntity();
        solicitud.setCodigo("CONC-" + UUID.randomUUID().toString().substring(0, 12));
        solicitud.setSolicitante(solicitante);
        solicitud.setEstado(estado);
        solicitud.setTitulo("Solicitud concurrente");
        solicitud.setDescripcion("Prueba de concurrencia");
        solicitud.setUbicacion("Laboratorio 10");
        solicitud.setPolitica(politicaVigente());
        solicitud.setCalendarioVersion(1);
        return solicitudRepository.save(solicitud);
    }

    private List<Integer> ejecutarEnParalelo(Callable<Integer> primera, Callable<Integer> segunda) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            Future<Integer> uno = executor.submit(() -> {
                inicio.await();
                return primera.call();
            });
            Future<Integer> dos = executor.submit(() -> {
                inicio.await();
                return segunda.call();
            });
            inicio.countDown();

            return List.of(uno.get(), dos.get());
        } finally {
            executor.shutdownNow();
        }
    }
}
