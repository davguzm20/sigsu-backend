package com.sigsu.backend.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Arrays;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FlywayIntegrationTest extends IntegrationTestBase {

    @Autowired
    private Flyway flyway;

    @Test
    @DisplayName("INT-11 Flyway aplica V1 a V7 sobre una base vacía")
    void appliesMigrationsOnAnEmptyDatabase() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("7");
        assertThat(Arrays.stream(flyway.info().applied())
                .map(info -> info.getVersion().getVersion())
                .toList())
                .containsExactly("1", "2", "3", "4", "5", "6", "7");
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(jdbcTemplate.queryForList("SHOW TABLES", String.class))
                .contains("areas", "categorias", "prioridades", "usuarios", "solicitudes", "asignaciones",
                        "seguimientos", "evidencias", "historial_estados", "politicas", "politica_plazos",
                        "feriados", "calificaciones", "revisiones", "notificaciones", "reaperturas");
    }

    @Test
    @DisplayName("INT-13 las semillas dejan tres prioridades, quince plazos y quince feriados")
    void seedsTheInitialPolicyAndCalendar() {
        assertThat(jdbcTemplate.queryForList("SELECT codigo FROM prioridades ORDER BY nivel", String.class))
                .containsExactly("BAJA", "MEDIA", "ALTA");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM areas", Integer.class)).isEqualTo(5);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM categorias", Integer.class)).isEqualTo(9);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM politica_plazos WHERE politica_id = 1",
                Integer.class)).isEqualTo(15);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM feriados WHERE version = 1",
                Integer.class)).isEqualTo(15);

        Map<String, Object> alta = jdbcTemplate.queryForMap("""
                SELECT
                    SUM(CASE WHEN estado = 'REGISTRADA' THEN horas_habiles END) AS registrada,
                    SUM(CASE WHEN estado = 'EN_EVALUACION' THEN horas_habiles END) AS evaluacion,
                    SUM(CASE WHEN estado = 'ASIGNADA' THEN horas_habiles END) AS asignada,
                    SUM(CASE WHEN estado = 'EN_ATENCION' THEN horas_habiles END) AS atencion,
                    SUM(CASE WHEN estado = 'RESUELTA' THEN horas_habiles END) AS revision
                FROM politica_plazos pp
                JOIN prioridades pr ON pr.id = pp.prioridad_id
                WHERE pp.politica_id = 1 AND pr.codigo = 'ALTA'
                """);
        assertThat(((Number) alta.get("registrada")).intValue()).isEqualTo(2);
        assertThat(((Number) alta.get("evaluacion")).intValue()).isEqualTo(4);
        assertThat(((Number) alta.get("asignada")).intValue()).isEqualTo(2);
        assertThat(((Number) alta.get("atencion")).intValue()).isEqualTo(8);
        assertThat(((Number) alta.get("revision")).intValue()).isEqualTo(24);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM feriados WHERE version = 1 AND fecha = '2026-06-29'", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("INT-14 el esquema nuevo elimina fecha límite y área predeterminada")
    void removesTheOldColumns() {
        assertThat(jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = 'solicitudes'", String.class))
                .contains("politica_id", "calendario_version", "tipo_cierre", "solicitud_principal_id")
                .doesNotContain("fecha_limite");
        assertThat(jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = 'categorias'", String.class))
                .doesNotContain("area_predeterminada_id");
        assertThat(jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = 'asignaciones'", String.class))
                .contains("supervisor_id")
                .doesNotContain("asignado_por_id");
    }
}
