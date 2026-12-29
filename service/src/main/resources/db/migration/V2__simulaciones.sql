-- Simulaciones de retiro parcial (reemplaza a RETCESPF). Tipos portables entre PostgreSQL y H2.
CREATE TABLE simulacion_retiro (
    id                UUID                     NOT NULL,
    fecha_radicacion  DATE                     NOT NULL,
    motivo            VARCHAR(2)               NOT NULL,
    fecha_afiliacion  DATE                     NOT NULL,
    saldo_disponible  NUMERIC(15, 2)           NOT NULL,
    valor_embargos    NUMERIC(15, 2)           NOT NULL,
    valor_matricula   NUMERIC(13, 0)           NOT NULL,
    monto_solicitado  NUMERIC(13, 0)           NOT NULL,
    codigo_resultado  VARCHAR(3)               NOT NULL,
    monto_aprobado    NUMERIC(13, 0)           NOT NULL,
    fecha_valoracion  DATE,
    creada_en         TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_simulacion_retiro PRIMARY KEY (id)
);

-- Explicación original del resultado, en el orden en que se evaluaron las reglas.
CREATE TABLE simulacion_regla (
    simulacion_id  UUID         NOT NULL,
    orden          SMALLINT     NOT NULL,
    regla          VARCHAR(10)  NOT NULL,
    resultado      VARCHAR(20)  NOT NULL,
    politica       VARCHAR(30),
    detalle        VARCHAR(300) NOT NULL,
    CONSTRAINT pk_simulacion_regla PRIMARY KEY (simulacion_id, orden),
    CONSTRAINT fk_simulacion_regla FOREIGN KEY (simulacion_id) REFERENCES simulacion_retiro (id)
);
