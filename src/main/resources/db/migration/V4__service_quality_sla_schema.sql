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

ALTER TABLE solicitudes
    ADD COLUMN politica_id INT UNSIGNED NOT NULL AFTER area_id,
    ADD COLUMN calendario_version INT UNSIGNED NOT NULL AFTER politica_id,
    ADD CONSTRAINT fk_solicitudes_politica FOREIGN KEY (politica_id) REFERENCES politicas(id);
