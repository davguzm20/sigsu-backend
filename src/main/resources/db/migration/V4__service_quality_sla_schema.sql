CREATE TABLE politicas (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    version INT UNSIGNED NOT NULL,
    vigente_desde DATETIME NOT NULL,
    inicio_manana TIME NOT NULL,
    fin_manana TIME NOT NULL,
    inicio_tarde TIME NOT NULL,
    fin_tarde TIME NOT NULL,
    administrador_id INT UNSIGNED NULL,
    creado_en DATETIME NOT NULL,
    CONSTRAINT pk_politicas PRIMARY KEY (id),
    CONSTRAINT uq_politicas_version UNIQUE (version),
    CONSTRAINT fk_politicas_administrador FOREIGN KEY (administrador_id) REFERENCES usuarios(id),
    CONSTRAINT ck_politicas_horario CHECK (inicio_manana < fin_manana AND inicio_tarde < fin_tarde)
);

CREATE TABLE politica_plazos (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    politica_id INT UNSIGNED NOT NULL,
    prioridad_id INT UNSIGNED NOT NULL,
    categoria_id INT UNSIGNED NULL,
    categoria_clave INT UNSIGNED AS (COALESCE(categoria_id, 0)) STORED,
    estado VARCHAR(20) NOT NULL,
    horas_habiles INT UNSIGNED NOT NULL,
    CONSTRAINT pk_politica_plazos PRIMARY KEY (id),
    CONSTRAINT fk_politica_plazos_politica FOREIGN KEY (politica_id) REFERENCES politicas(id),
    CONSTRAINT fk_politica_plazos_prioridad FOREIGN KEY (prioridad_id) REFERENCES prioridades(id),
    CONSTRAINT fk_politica_plazos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias(id),
    CONSTRAINT uq_politica_plazos UNIQUE (politica_id, prioridad_id, categoria_clave, estado),
    CONSTRAINT ck_politica_plazos_horas CHECK (horas_habiles > 0),
    CONSTRAINT ck_politica_plazos_estado CHECK (estado IN ('REGISTRADA', 'EN_EVALUACION', 'ASIGNADA', 'EN_ATENCION', 'RESUELTA'))
);

CREATE TABLE feriados (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    version INT UNSIGNED NOT NULL,
    vigente_desde DATETIME NOT NULL,
    fecha DATE NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    creado_en DATETIME NOT NULL,
    CONSTRAINT pk_feriados PRIMARY KEY (id),
    CONSTRAINT uq_feriados_version_fecha UNIQUE (version, fecha)
);

CREATE TABLE calificaciones (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    solicitud_id INT UNSIGNED NOT NULL,
    nota TINYINT UNSIGNED NOT NULL,
    comentario VARCHAR(500) NULL,
    creado_en DATETIME NOT NULL,
    CONSTRAINT pk_calificaciones PRIMARY KEY (id),
    CONSTRAINT fk_calificaciones_solicitud FOREIGN KEY (solicitud_id) REFERENCES solicitudes(id),
    CONSTRAINT ck_calificaciones_nota CHECK (nota BETWEEN 1 AND 5),
    INDEX idx_calificaciones_solicitud_fecha (solicitud_id, creado_en)
);

CREATE TABLE revisiones (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    solicitud_id INT UNSIGNED NOT NULL,
    causa VARCHAR(250) NOT NULL,
    accion TEXT NULL,
    vence_en DATETIME NOT NULL,
    creado_en DATETIME NOT NULL,
    cerrada_en DATETIME NULL,
    supervisor_id INT UNSIGNED NULL,
    CONSTRAINT pk_revisiones PRIMARY KEY (id),
    CONSTRAINT fk_revisiones_solicitud FOREIGN KEY (solicitud_id) REFERENCES solicitudes(id),
    CONSTRAINT fk_revisiones_supervisor FOREIGN KEY (supervisor_id) REFERENCES usuarios(id),
    INDEX idx_revisiones_solicitud_abierta (solicitud_id, cerrada_en),
    INDEX idx_revisiones_vence (vence_en)
);

CREATE TABLE notificaciones (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    destinatario_id INT UNSIGNED NOT NULL,
    solicitud_id INT UNSIGNED NOT NULL,
    tipo_evento VARCHAR(40) NOT NULL,
    leida BOOLEAN NOT NULL DEFAULT FALSE,
    clave_evento VARCHAR(100) NOT NULL,
    creado_en DATETIME NOT NULL,
    CONSTRAINT pk_notificaciones PRIMARY KEY (id),
    CONSTRAINT uq_notificaciones_clave UNIQUE (clave_evento),
    CONSTRAINT fk_notificaciones_destinatario FOREIGN KEY (destinatario_id) REFERENCES usuarios(id),
    CONSTRAINT fk_notificaciones_solicitud FOREIGN KEY (solicitud_id) REFERENCES solicitudes(id),
    INDEX idx_notificaciones_destinatario_fecha (destinatario_id, creado_en),
    INDEX idx_notificaciones_solicitud (solicitud_id)
);

CREATE TABLE reaperturas (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    solicitud_id INT UNSIGNED NOT NULL,
    estado VARCHAR(20) NOT NULL,
    solicitada_en DATETIME NOT NULL,
    supervisor_id INT UNSIGNED NULL,
    decidida_en DATETIME NULL,
    motivo_decision VARCHAR(250) NULL,
    solucion_anterior TEXT NULL,
    tecnico_anterior_id INT UNSIGNED NULL,
    CONSTRAINT pk_reaperturas PRIMARY KEY (id),
    CONSTRAINT fk_reaperturas_solicitud FOREIGN KEY (solicitud_id) REFERENCES solicitudes(id),
    CONSTRAINT fk_reaperturas_supervisor FOREIGN KEY (supervisor_id) REFERENCES usuarios(id),
    CONSTRAINT fk_reaperturas_tecnico FOREIGN KEY (tecnico_anterior_id) REFERENCES usuarios(id),
    CONSTRAINT ck_reaperturas_estado CHECK (estado IN ('PENDIENTE', 'APROBADA', 'RECHAZADA')),
    CONSTRAINT ck_reaperturas_decision CHECK (estado = 'PENDIENTE' OR (supervisor_id IS NOT NULL AND decidida_en IS NOT NULL AND motivo_decision IS NOT NULL)),
    INDEX idx_reaperturas_solicitud_estado (solicitud_id, estado)
);

ALTER TABLE solicitudes
    ADD COLUMN politica_id INT UNSIGNED NOT NULL AFTER area_id,
    ADD COLUMN calendario_version INT UNSIGNED NOT NULL AFTER politica_id,
    ADD CONSTRAINT fk_solicitudes_politica FOREIGN KEY (politica_id) REFERENCES politicas(id);
