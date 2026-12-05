package com.sigsu.backend.integration;

import com.jayway.jsonpath.JsonPath;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FunctionalApiIntegrationTest extends IntegrationTestBase {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("FUN-17 a FUN-19 cubren login, perfil, logout y roles")
    void coversAuthenticationAndSessionEndpoints() throws Exception {
        UsuarioEntity solicitante = createUser("login", RolEnum.SOLICITANTE);
        solicitante.setPasswordHash(passwordEncoder.encode("secreta123"));
        usuarioRepository.save(solicitante);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + solicitante.getCorreo() + "\",\"contrasena\":\"secreta123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(get("/api/auth/perfil")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(solicitante.getCorreo()));

        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/usuarios/roles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    @DisplayName("FUN-20 a FUN-24 cubren código, seguimientos, estados y evidencias")
    void coversRequestQueryEndpoints() throws Exception {
        UsuarioEntity solicitante = createUser("consulta", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);

        mockMvc.perform(get("/api/solicitudes/codigo/" + solicitud.getCodigo())
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(solicitud.getId()));

        mockMvc.perform(post("/api/solicitudes/" + solicitud.getId() + "/seguimientos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Estoy revisando el caso\",\"tipo\":\"COMENTARIO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contenido").value("Estoy revisando el caso"));

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId() + "/seguimientos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/solicitudes/estados")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)));

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId() + "/evidencias")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FUN-25 a FUN-27 cubren usuarios, catálogos y revisiones")
    void coversAdminAndRevisionEndpoints() throws Exception {
        UsuarioEntity admin = createUser("admin", RolEnum.ADMINISTRADOR);
        UsuarioEntity supervisor = createUser("sup", RolEnum.SUPERVISOR);
        String correo = unique("nuevo") + "@sigsu.local";

        MvcResult creado = mockMvc.perform(post("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"Nuevo\",\"apellidos\":\"Tecnico\",\"correo\":\"" + correo
                                + "\",\"contrasena\":\"secreta123\",\"rol\":\"TECNICO\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Integer usuarioId = JsonPath.read(creado.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + usuarioId + ")]").exists());

        mockMvc.perform(put("/api/usuarios/" + usuarioId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"Nuevo\",\"apellidos\":\"Tecnico\",\"correo\":\"" + correo
                                + "\",\"activo\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/usuarios/" + usuarioId + "/rol")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"SUPERVISOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("SUPERVISOR"));

        mockMvc.perform(get("/api/usuarios/tecnicos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor)))
                .andExpect(status().isOk());

        String codigoCategoria = unique("CAT");
        MvcResult categoriaCreada = mockMvc.perform(post("/api/categorias")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoCategoria + "\",\"nombre\":\"Categoría "
                                + codigoCategoria + "\",\"descripcion\":\"Prueba\",\"activo\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        Integer categoriaId = JsonPath.read(categoriaCreada.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(put("/api/categorias/" + categoriaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoCategoria + "\",\"nombre\":\"Categoría editada\","
                                + "\"descripcion\":\"Prueba\",\"activo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Categoría editada"));

        mockMvc.perform(delete("/api/categorias/" + categoriaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNoContent());

        String codigoPrioridad = unique("PRI");
        MvcResult prioridadCreada = mockMvc.perform(post("/api/prioridades")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoPrioridad + "\",\"nombre\":\"Prioridad "
                                + codigoPrioridad + "\",\"nivel\":99,\"descripcion\":\"Prueba\",\"activo\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        Integer prioridadId = JsonPath.read(prioridadCreada.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(put("/api/prioridades/" + prioridadId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoPrioridad + "\",\"nombre\":\"Prioridad editada\","
                                + "\"nivel\":99,\"descripcion\":\"Prueba\",\"activo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Prioridad editada"));

        mockMvc.perform(delete("/api/prioridades/" + prioridadId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNoContent());

        String codigoArea = unique("AREA");
        MvcResult areaCreada = mockMvc.perform(post("/api/areas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoArea + "\",\"nombre\":\"Área " + codigoArea
                                + "\",\"descripcion\":\"Prueba\",\"activo\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        Integer areaId = JsonPath.read(areaCreada.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(put("/api/areas/" + areaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoArea + "\",\"nombre\":\"Área editada\","
                                + "\"descripcion\":\"Prueba\",\"activo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Área editada"));

        mockMvc.perform(delete("/api/areas/" + areaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNoContent());

        UsuarioEntity solicitante = createUser("rev", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.RESUELTA);
        RevisionEntity revision = new RevisionEntity();
        revision.setSolicitud(solicitud);
        revision.setCausa("Calificación baja");
        revision.setVenceEn(LocalDateTime.now().plusHours(8));
        revisionRepository.save(revision);

        mockMvc.perform(get("/api/revisiones")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(put("/api/revisiones/" + revision.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"causa\":\"Revisada\",\"accion\":\"Se contactó al técnico\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cerradaEn").isNotEmpty());
    }
}
