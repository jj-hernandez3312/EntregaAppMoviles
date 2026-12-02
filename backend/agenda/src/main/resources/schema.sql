CREATE TABLE IF NOT EXISTS citas (
    instalacion UUID NOT NULL,
    id VARCHAR(64) NOT NULL,
    profesional_id INTEGER NOT NULL,
    fecha VARCHAR(10) NOT NULL,
    hora VARCHAR(5) NOT NULL,
    motivo VARCHAR(120) NOT NULL,
    estado VARCHAR(12) NOT NULL,
    creada_millis BIGINT NOT NULL,
    recordatorio BOOLEAN NOT NULL,
    PRIMARY KEY (instalacion, id)
);

CREATE TABLE IF NOT EXISTS reservas_horario (
    instalacion UUID NOT NULL,
    cita_id VARCHAR(64) NOT NULL,
    profesional_id INTEGER NOT NULL,
    fecha VARCHAR(10) NOT NULL,
    hora VARCHAR(5) NOT NULL,
    PRIMARY KEY (instalacion, cita_id),
    UNIQUE (profesional_id, fecha, hora),
    UNIQUE (instalacion, fecha, hora),
    FOREIGN KEY (instalacion, cita_id) REFERENCES citas(instalacion, id) ON DELETE CASCADE
);
