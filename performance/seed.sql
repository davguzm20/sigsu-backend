INSERT INTO usuarios (nombres, apellidos, correo, password_hash, rol, vinculo, area_id, activo, creado_en, actualizado_en)
VALUES
('Supervisor', 'Carga', 'perf-supervisor@sigsu.local', '$2a$10$ZUTZ7k831agI0HyqqfAZYOq6tFkunLmqbS9kEOMEb2ANPc2O5Grhe', 'SUPERVISOR', NULL, NULL, TRUE, NOW(), NOW()),
('Tecnico', 'Carga', 'perf-tecnico@sigsu.local', '$2a$10$ZUTZ7k831agI0HyqqfAZYOq6tFkunLmqbS9kEOMEb2ANPc2O5Grhe', 'TECNICO', NULL, (SELECT id FROM areas WHERE codigo = 'SISTEMAS'), TRUE, NOW(), NOW()),
('Solicitante', 'Carga', 'perf-solicitante@sigsu.local', '$2a$10$ZUTZ7k831agI0HyqqfAZYOq6tFkunLmqbS9kEOMEb2ANPc2O5Grhe', 'SOLICITANTE', 'ESTUDIANTE', NULL, TRUE, NOW(), NOW());

DELIMITER //

CREATE PROCEDURE seed_performance_requests()
BEGIN
  DECLARE i INT DEFAULT 1;
  DECLARE v_solicitante INT;
  DECLARE v_categoria INT;
  DECLARE v_prioridad INT;
  DECLARE v_area INT;
  DECLARE v_politica INT;

  SELECT id INTO v_solicitante FROM usuarios WHERE correo = 'perf-solicitante@sigsu.local';
  SELECT id INTO v_categoria FROM categorias WHERE codigo = 'REDES';
  SELECT id INTO v_prioridad FROM prioridades WHERE codigo = 'MEDIA';
  SELECT id INTO v_area FROM areas WHERE codigo = 'SISTEMAS';
  SELECT id INTO v_politica FROM politicas ORDER BY version DESC LIMIT 1;

  WHILE i <= 1000 DO
    INSERT INTO solicitudes (codigo, solicitante_id, categoria_id, prioridad_id, estado, area_id,
                             politica_id, calendario_version, titulo, descripcion, ubicacion,
                             creado_en, actualizado_en)
    VALUES (CONCAT('SOL-PERF-', LPAD(i, 6, '0')), v_solicitante, v_categoria, v_prioridad,
            'REGISTRADA', v_area, v_politica, 1, CONCAT('Solicitud de carga ', i),
            'Datos para la prueba de carga', 'Laboratorio de carga', NOW(), NOW());
    SET i = i + 1;
  END WHILE;
END//

DELIMITER ;

CALL seed_performance_requests();
DROP PROCEDURE seed_performance_requests;
