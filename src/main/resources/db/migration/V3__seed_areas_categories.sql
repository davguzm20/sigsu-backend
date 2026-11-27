INSERT INTO areas (codigo, nombre, descripcion, activo, creado_en, actualizado_en) VALUES
('SISTEMAS', 'Sistemas', 'Soporte de software, equipos y conectividad', TRUE, NOW(), NOW()),
('MANTENIMIENTO', 'Mantenimiento', 'Electricidad, plomería y obra civil', TRUE, NOW(), NOW()),
('SERVICIOS_GENERALES', 'Servicios generales', 'Mobiliario, aseo y espacios comunes', TRUE, NOW(), NOW()),
('LABORATORIOS', 'Laboratorios', 'Equipos y recursos de laboratorio', TRUE, NOW(), NOW()),
('BIBLIOTECA', 'Biblioteca', 'Servicios bibliotecarios', TRUE, NOW(), NOW());

INSERT INTO categorias (codigo, nombre, descripcion, activo, creado_en, actualizado_en) VALUES
('SOFTWARE', 'Software', 'Incidencias de aplicaciones y programas', TRUE, NOW(), NOW()),
('REDES', 'Redes', 'Conectividad, cableado y accesos de red', TRUE, NOW(), NOW()),
('EQUIPOS', 'Equipos de cómputo', 'Fallas de computadores e impresoras', TRUE, NOW(), NOW()),
('ELECTRICIDAD', 'Electricidad', 'Fallas eléctricas, luminarias y tomas', TRUE, NOW(), NOW()),
('PLOMERIA', 'Plomería', 'Fugas de agua, sanitarios y grifería', TRUE, NOW(), NOW()),
('MOBILIARIO', 'Mobiliario', 'Pupitres, mesas, sillas y puertas', TRUE, NOW(), NOW()),
('LIMPIEZA', 'Limpieza', 'Aseo de aulas y espacios comunes', TRUE, NOW(), NOW()),
('EQUIPOS_LABORATORIO', 'Equipos de laboratorio', 'Fallas de equipos y recursos de laboratorio', TRUE, NOW(), NOW()),
('SERVICIOS_BIBLIOTECA', 'Servicios de biblioteca', 'Préstamos, catálogo y puestos de estudio', TRUE, NOW(), NOW());
