-- No se guardan saldo ni embargos (minimización de datos).
CREATE TABLE simulacion (
    id               UUID PRIMARY KEY,
    fecha_radicacion DATE                     NOT NULL,
    motivo           VARCHAR(2)               NOT NULL,
    monto_solicitado NUMERIC(13, 0)           NOT NULL,
    codigo_resultado VARCHAR(3)               NOT NULL
        CHECK (codigo_resultado IN ('A00', 'A01', 'R01', 'R02', 'R03', 'R04')),
    monto_aprobado   NUMERIC(13, 0)           NOT NULL CHECK (monto_aprobado >= 0),
    fecha_valoracion DATE,
    creada_en        TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_simulacion_fecha_valoracion
        CHECK ((fecha_valoracion IS NOT NULL) = (codigo_resultado IN ('A00', 'A01')))
);
