INSERT INTO usuarios (nombres, apellidos, correo, password_hash, rol, vinculo, area_id, activo, creado_en, actualizado_en)
VALUES
('Supervisor', 'Demo', 'supervisor@sigsu.local', '$2a$10$ZUTZ7k831agI0HyqqfAZYOq6tFkunLmqbS9kEOMEb2ANPc2O5Grhe', 'SUPERVISOR', NULL, NULL, TRUE, NOW(), NOW()),
('Tecnico', 'Demo', 'tecnico@sigsu.local', '$2a$10$ZUTZ7k831agI0HyqqfAZYOq6tFkunLmqbS9kEOMEb2ANPc2O5Grhe', 'TECNICO', NULL, (SELECT id FROM areas WHERE codigo = 'SISTEMAS'), TRUE, NOW(), NOW()),
('Solicitante', 'Demo', 'solicitante@sigsu.local', '$2a$10$ZUTZ7k831agI0HyqqfAZYOq6tFkunLmqbS9kEOMEb2ANPc2O5Grhe', 'SOLICITANTE', 'ESTUDIANTE', NULL, TRUE, NOW(), NOW());

INSERT INTO solicitudes (codigo, solicitante_id, categoria_id, prioridad_id, estado, area_id, politica_id, calendario_version, titulo, descripcion, ubicacion, creado_en, actualizado_en)
VALUES (
  'SOL-DAST-0001',
  (SELECT id FROM usuarios WHERE correo = 'solicitante@sigsu.local'),
  (SELECT id FROM categorias WHERE codigo = 'REDES'),
  (SELECT id FROM prioridades WHERE codigo = 'MEDIA'),
  'REGISTRADA',
  (SELECT id FROM areas WHERE codigo = 'SISTEMAS'),
  (SELECT id FROM politicas ORDER BY version DESC LIMIT 1),
  1,
  'Solicitud DAST',
  'Solicitud creada para el escaneo dinamico',
  'Laboratorio DAST',
  NOW(),
  NOW()
);
