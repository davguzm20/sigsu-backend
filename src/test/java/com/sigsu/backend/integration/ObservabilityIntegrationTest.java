package com.sigsu.backend.integration;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ObservabilityIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("IT-OBS-01 expone salud, liveness y readiness sin autenticación")
    void exposesHealthProbes() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("IT-OBS-02 publica el endpoint de Prometheus con métricas de negocio")
    void exposesPrometheusMetrics() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("sigsu_solicitudes_open")))
                .andExpect(content().string(containsString("sigsu_sla_overdue")))
                .andExpect(content().string(containsString("jvm_memory_used_bytes")));
    }

    @Test
    @DisplayName("IT-OBS-03 exige el rol administrador para los endpoints de gestión")
    void protectsManagementEndpoints() throws Exception {
        UsuarioEntity solicitante = createUser("obs-solicitante", RolEnum.SOLICITANTE);
        UsuarioEntity admin = createUser("obs-admin", RolEnum.ADMINISTRADOR);

        mockMvc.perform(get("/actuator/metrics"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/metrics").header("Authorization", bearer(solicitante)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/actuator/metrics").header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("IT-OBS-04 propaga el requestId al encabezado y al cuerpo de error")
    void propagatesRequestId() throws Exception {
        mockMvc.perform(get("/api/auth/perfil").header("X-Request-Id", "soporte-2026-0001"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Request-Id", "soporte-2026-0001"))
                .andExpect(jsonPath("$.requestId").value("soporte-2026-0001"));
    }

    @Test
    @DisplayName("IT-OBS-05 expone el estado del planificador de vencimientos")
    void exposesSchedulerHealth() throws Exception {
        UsuarioEntity admin = createUser("obs-health-admin", RolEnum.ADMINISTRADOR);

        mockMvc.perform(get("/actuator/health").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.notificationScheduler.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"));
    }

    @Test
    @DisplayName("IT-OBS-06 permite consultar una métrica de negocio por el endpoint de métricas")
    void exposesBusinessMetric() throws Exception {
        UsuarioEntity admin = createUser("obs-metrics-admin", RolEnum.ADMINISTRADOR);

        mockMvc.perform(get("/actuator/metrics/sigsu.solicitudes.open")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("sigsu.solicitudes.open"))
                .andExpect(jsonPath("$.measurements[0].value").exists());
    }
}
