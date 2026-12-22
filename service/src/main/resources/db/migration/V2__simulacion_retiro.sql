-- Simulaciones de retiro parcial. Equivale a RETCESPF (spec/spec.md, sección 4).
-- Solo se consulta por id, así que no necesita más índices que el de la llave primaria.
CREATE TABLE simulacion_retiro (
    id               UUID                     NOT NULL,
    fecha_radicacion DATE                     NOT NULL,
    motivo           VARCHAR(2)               NOT NULL,
    fecha_afiliacion DATE                     NOT NULL,
    saldo_disponible NUMERIC(15, 2)           NOT NULL,
    valor_embargos   NUMERIC(15, 2)           NOT NULL,
    valor_matricula  NUMERIC(13, 0)           NOT NULL,
    monto_solicitado NUMERIC(13, 0)           NOT NULL,
    codigo_resultado VARCHAR(3)               NOT NULL,
    monto_aprobado   NUMERIC(13, 0)           NOT NULL,
    fecha_valoracion DATE,
    creada_en        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_simulacion_retiro PRIMARY KEY (id),
    CONSTRAINT ck_simulacion_retiro_entradas CHECK (
        saldo_disponible >= 0 AND valor_embargos >= 0 AND valor_matricula >= 0),
    CONSTRAINT ck_simulacion_retiro_codigo CHECK (
        codigo_resultado IN ('A00', 'A01', 'R01', 'R02', 'R03', 'R04')),
    CONSTRAINT ck_simulacion_retiro_motivo CHECK (
        codigo_resultado NOT IN ('A00', 'A01') OR motivo IN ('VI', 'ED')),
    CONSTRAINT ck_simulacion_retiro_monto CHECK (
        CASE codigo_resultado
            WHEN 'A00' THEN monto_aprobado > 0 AND monto_aprobado = monto_solicitado
            WHEN 'A01' THEN monto_aprobado >= 0 AND monto_aprobado < monto_solicitado
            ELSE monto_aprobado = 0
        END),
    CONSTRAINT ck_simulacion_retiro_fecha CHECK (
        CASE
            WHEN codigo_resultado IN ('A00', 'A01')
                THEN fecha_valoracion IS NOT NULL AND fecha_valoracion >= fecha_radicacion
            ELSE fecha_valoracion IS NULL
        END)
);

COMMENT ON TABLE simulacion_retiro IS 'Simulaciones de retiro parcial de cesantías, aprobadas y rechazadas';
COMMENT ON COLUMN simulacion_retiro.motivo IS 'Motivo recibido, sin validar: uno desconocido se guarda con resultado R01';
COMMENT ON COLUMN simulacion_retiro.fecha_valoracion IS 'Nula en los rechazos (RN-16)';
COMMENT ON COLUMN simulacion_retiro.creada_en IS 'Dato técnico asignado por la base; ninguna regla lo usa';
