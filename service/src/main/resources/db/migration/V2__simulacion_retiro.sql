-- Simulaciones de retiro parcial. Equivale a RETCESPF: datos de entrada y resultado en un mismo registro.
CREATE TABLE simulacion_retiro (
    id                UUID                     PRIMARY KEY,
    creada_por        VARCHAR(100)             NOT NULL,
    creada_en         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_radicacion  DATE                     NOT NULL,
    motivo            VARCHAR(10)              NOT NULL,
    fecha_afiliacion  DATE                     NOT NULL,
    saldo_disponible  NUMERIC(15, 2)           NOT NULL,
    valor_embargos    NUMERIC(15, 2)           NOT NULL,
    valor_matricula   NUMERIC(13, 0)           NOT NULL,
    monto_solicitado  NUMERIC(13, 0)           NOT NULL,
    codigo_resultado  VARCHAR(3)               NOT NULL,
    monto_aprobado    NUMERIC(13, 0)           NOT NULL,
    fecha_valoracion  DATE,
    CONSTRAINT ck_simulacion_codigo
        CHECK (codigo_resultado IN ('A00', 'A01', 'R01', 'R02', 'R03', 'R04')),
    CONSTRAINT ck_simulacion_resultado
        CHECK ((codigo_resultado IN ('A00', 'A01') AND fecha_valoracion IS NOT NULL)
            OR (codigo_resultado NOT IN ('A00', 'A01') AND fecha_valoracion IS NULL AND monto_aprobado = 0))
);
