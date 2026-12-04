package com.sigsu.backend.integration;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.notificaciones.entities.NotificacionEntity;
import com.sigsu.backend.notificaciones.entities.TipoEventoEnum;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("SEG-01 las rutas protegidas rechazan el acceso anónimo")
    void rejectsAnonymousAccess() throws Exception {
        for (String ruta : List.of("/api/solicitudes", "/api/dashboard", "/api/usuarios", "/api/notificaciones")) {
            mockMvc.perform(get(ruta)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    @DisplayName("SEG-02 a SEG-05 cada rol respeta sus límites")
    void enforcesRoleBoundaries() throws Exception {
        UsuarioEntity solicitante = createUser("seg-sol", RolEnum.SOLICITANTE);
        UsuarioEntity otro = createUser("seg-otro", RolEnum.SOLICITANTE);
        UsuarioEntity tecnico = createUser("seg-tec", RolEnum.TECNICO);
        UsuarioEntity supervisor = createUser("seg-sup", RolEnum.SUPERVISOR);
        UsuarioEntity admin = createUser("seg-admin", RolEnum.ADMINISTRADOR);
        SolicitudEntity solicitud = createSolicitud(solicitante, EstadoSolicitudEnum.REGISTRADA);

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tecnico)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearer(supervisor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"X\",\"apellidos\":\"Y\",\"correo\":\"x@y.local\","
                                + "\"contrasena\":\"secreta123\",\"rol\":\"TECNICO\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Prueba\",\"descripcion\":\"Prueba\",\"ubicacion\":\"Oficina\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/solicitudes/" + solicitud.getId() + "/clasificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoriaId\":1,\"prioridadId\":1,\"areaId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("SEG-06 a SEG-10 los recursos ajenos no se filtran")
    void rejectsIdorOnOwnedResources() throws Exception {
        UsuarioEntity dueno = createUser("idor-uno", RolEnum.SOLICITANTE);
        UsuarioEntity otro = createUser("idor-dos", RolEnum.SOLICITANTE);
        SolicitudEntity solicitud = createSolicitud(dueno, EstadoSolicitudEnum.REGISTRADA);

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId() + "/seguimientos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId() + "/evidencias")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/solicitudes/" + solicitud.getId() + "/calificacion")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isForbidden());

        NotificacionEntity notificacion = new NotificacionEntity();
        notificacion.setDestinatario(dueno);
        notificacion.setSolicitud(solicitud);
        notificacion.setTipoEvento(TipoEventoEnum.CAMBIO_ESTADO);
        notificacion.setLeida(false);
        notificacion.setClaveEvento("SEG:1:1");
        notificacionRepository.save(notificacion);

        mockMvc.perform(put("/api/notificaciones/" + notificacion.getId() + "/leida")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otro)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("SEG-11 a SEG-15 rechazan entradas inválidas e inyección")
    void rejectsInvalidAndInjectedInput() throws Exception {
        UsuarioEntity solicitante = createUser("seg-input", RolEnum.SOLICITANTE);

        mockMvc.perform(get("/api/solicitudes?estado=INVENTADO")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"' OR 1=1 -- <script>alert(1)</script>\","
                                + "\"descripcion\":\"<img src=x onerror=alert(1)>\",\"ubicacion\":\"Oficina\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("' OR 1=1 -- <script>alert(1)</script>"));

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"Ana\",\"apellidos\":\"Prueba\",\"correo\":\""
                                + unique("mass") + "@sigsu.local\",\"contrasena\":\"secreta123\","
                                + "\"vinculo\":\"ESTUDIANTE\",\"rol\":\"ADMINISTRADOR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"));

        mockMvc.perform(post("/api/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(solicitante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{malformado"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("SEG-18 a SEG-20 validan el token y leen el rol de la base")
    void validatesTokensAndRoleChanges() throws Exception {
        UsuarioEntity tecnico = createUser("seg-jwt", RolEnum.TECNICO);
        String token = bearer(tecnico);

        mockMvc.perform(get("/api/auth/perfil").header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());

        tecnico.setActivo(false);
        usuarioRepository.save(tecnico);
        mockMvc.perform(get("/api/auth/perfil").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized());

        UsuarioEntity activo = createUser("seg-role", RolEnum.TECNICO);
        String tokenActivo = bearer(activo);
        UsuarioEntity admin = createUser("seg-role-admin", RolEnum.ADMINISTRADOR);

        mockMvc.perform(put("/api/usuarios/" + activo.getId() + "/rol")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"SUPERVISOR\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard").header(HttpHeaders.AUTHORIZATION, tokenActivo))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("SEG-21 a SEG-23 aplican CORS y cabeceras de seguridad")
    void enforcesCorsAndHeaders() throws Exception {
        UsuarioEntity user = createUser("seg-cors", RolEnum.SOLICITANTE);

        mockMvc.perform(options("/api/solicitudes")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));

        mockMvc.perform(options("/api/solicitudes")
                        .header(HttpHeaders.ORIGIN, "https://ejemplo.invalido")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/auth/perfil").header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    @DisplayName("SEG-31 a SEG-34 documentan logout, exposición y datos sensibles")
    void documentsLogoutExposureAndSensitiveData() throws Exception {
        UsuarioEntity user = createUser("seg-logout", RolEnum.SOLICITANTE);
        String token = bearer(user);

        mockMvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/perfil").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))));

        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + user.getCorreo() + "\",\"contrasena\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales incorrectas"));
    }
}
