CREATE TABLE IF NOT EXISTS registros (
    instalacion UUID NOT NULL,
    id VARCHAR(64) NOT NULL,
    animo INTEGER NOT NULL CHECK (animo BETWEEN 1 AND 5),
    dominio VARCHAR(20) NOT NULL,
    nota VARCHAR(300) NOT NULL,
    fecha_millis BIGINT NOT NULL,
    PRIMARY KEY (instalacion, id)
);
