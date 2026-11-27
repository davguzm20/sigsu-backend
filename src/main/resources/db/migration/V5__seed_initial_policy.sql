INSERT INTO politicas (version, vigente_desde, inicio_manana, fin_manana, inicio_tarde, fin_tarde, administrador_id, creado_en) VALUES
(1, '2026-01-01 00:00:00', '08:00:00', '12:00:00', '13:00:00', '17:00:00', NULL, '2026-01-01 00:00:00');

INSERT INTO politica_plazos (politica_id, prioridad_id, categoria_id, estado, horas_habiles)
SELECT p.id, pr.id, NULL, r.estado, r.horas
FROM politicas p
CROSS JOIN (
    SELECT 'ALTA' AS prioridad_codigo, 'REGISTRADA' AS estado, 2 AS horas
    UNION ALL SELECT 'ALTA', 'EN_EVALUACION', 4
    UNION ALL SELECT 'ALTA', 'ASIGNADA', 2
    UNION ALL SELECT 'ALTA', 'EN_ATENCION', 8
    UNION ALL SELECT 'ALTA', 'RESUELTA', 24
    UNION ALL SELECT 'MEDIA', 'REGISTRADA', 4
    UNION ALL SELECT 'MEDIA', 'EN_EVALUACION', 8
    UNION ALL SELECT 'MEDIA', 'ASIGNADA', 4
    UNION ALL SELECT 'MEDIA', 'EN_ATENCION', 24
    UNION ALL SELECT 'MEDIA', 'RESUELTA', 24
    UNION ALL SELECT 'BAJA', 'REGISTRADA', 8
    UNION ALL SELECT 'BAJA', 'EN_EVALUACION', 16
    UNION ALL SELECT 'BAJA', 'ASIGNADA', 8
    UNION ALL SELECT 'BAJA', 'EN_ATENCION', 40
    UNION ALL SELECT 'BAJA', 'RESUELTA', 24
) r
JOIN prioridades pr ON pr.codigo = r.prioridad_codigo
WHERE p.version = 1;
