package com.sigsu.backend.integration;

import com.jayway.jsonpath.JsonPath;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RegistroDuplicadoIntegrationTest extends IntegrationTestBase {

    private static final String REGISTRO = """
            {"nombres":"Ana","apellidos":"Perez","correo":"ana.publica@sigsu.local",
             "contrasena":"secreta123","vinculo":"ESTUDIANTE","rol":"ADMINISTRADOR"}
            """;

    @Test
    @DisplayName("INT-15 el registro público crea solo SOLICITANTE e ignora el rol enviado")
    void publicRegistrationIgnoresTheRole() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"))
                .andExpect(jsonPath("$.vinculo").value("ESTUDIANTE"));

        UsuarioEntity registrado = usuarioRepository.findByCorreo("ana.publica@sigsu.local").orElseThrow();
        assertThat(registrado.getRol()).isEqualTo(RolEnum.SOLICITANTE);
        assertThat(registrado.getVinculo().name()).isEqualTo("ESTUDIANTE");
    }

    @Test
    @DisplayName("INT-16 el registro público rechaza un correo existente")
    void publicRegistrationRejectsDuplicateEmail() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya existe un usuario registrado con ese correo"));
    }

    @Test
    @DisplayName("INT-17 un envío idéntico devuelve 409 con el código de la solicitud existente")
    void rejectsAnIdenticalActiveRequest() throws Exception {
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        String body = "{\"titulo\":\"Falla de red\",\"descripcion\":\"Sin conexión\","
                + "\"ubicacion\":\"Laboratorio 3\"}";

        MvcResult first = mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = JsonPath.read(first.getResponse().getContentAsString(), "$.id");
        String codigo = JsonPath.read(first.getResponse().getContentAsString(), "$.codigo");

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_DUPLICADA"))
                .andExpect(jsonPath("$.solicitudExistenteId").value(id))
                .andExpect(jsonPath("$.solicitudExistenteCodigo").value(codigo))
                .andExpect(jsonPath("$.timestamp").value(endsWith("-05:00")));
    }

    @Test
    @DisplayName("INT-18 la prevención compara título y ubicación normalizados")
    void normalizesTitleAndLocation() throws Exception {
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        String first = "{\"titulo\":\"Falla   de RED\",\"descripcion\":\"Sin conexión\","
                + "\"ubicacion\":\"Laboratorio 3\"}";
        String second = "{\"titulo\":\"falla de red\",\"descripcion\":\"Otra descripción\","
                + "\"ubicacion\":\"laboratorio 3\"}";

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(second))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_DUPLICADA"));
    }

    @Test
    @DisplayName("INT-19 otra ubicación u otro solicitante no son duplicados")
    void allowsDifferentLocationOrOwner() throws Exception {
        UsuarioEntity owner = createUser("sol", RolEnum.SOLICITANTE);
        UsuarioEntity other = createUser("other", RolEnum.SOLICITANTE);
        String base = "{\"titulo\":\"Falla de red\",\"descripcion\":\"Sin conexión\",\"ubicacion\":\"Laboratorio 3\"}";
        String anotherLocation = "{\"titulo\":\"Falla de red\",\"descripcion\":\"Sin conexión\","
                + "\"ubicacion\":\"Laboratorio 4\"}";

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(base))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(anotherLocation))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(other))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(base))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("INT-20 una solicitud cerrada no bloquea un nuevo registro igual")
    void closedRequestsDoNotBlockNewOnes() throws Exception {
        UsuarioEntity solicitante = createUser("sol", RolEnum.SOLICITANTE);
        SolicitudEntity cerrada = createSolicitud(solicitante, EstadoSolicitudEnum.CERRADA);
        cerrada.setTitulo("Falla de red");
        cerrada.setUbicacion("Laboratorio 3");
        solicitudRepository.save(cerrada);

        String body = "{\"titulo\":\"Falla de red\",\"descripcion\":\"Sin conexión\","
                + "\"ubicacion\":\"Laboratorio 3\"}";

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }
}
