-- Simulaciones de retiro parcial (spec 3.3). Inmutables: solo INSERT y SELECT.
-- Tipos según RETCESPF: saldos 15P2, montos 13P0. Dinero en NUMERIC, nunca DOUBLE PRECISION.
CREATE TABLE simulacion_retiro (
    id                UUID           PRIMARY KEY,
    fecha_radicacion  DATE           NOT NULL,
    motivo            VARCHAR(2)     NOT NULL,
    fecha_afiliacion  DATE           NOT NULL,
    saldo_disponible  NUMERIC(15, 2) NOT NULL,
    valor_embargos    NUMERIC(15, 2) NOT NULL,
    valor_matricula   NUMERIC(13, 0) NOT NULL,
    monto_solicitado  NUMERIC(13, 0) NOT NULL,
    codigo_resultado  VARCHAR(3)     NOT NULL,
    monto_aprobado    NUMERIC(13, 0) NOT NULL,
    fecha_valoracion  DATE,
    creada_en         TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_simulacion_codigo CHECK (codigo_resultado IN ('A00', 'A01', 'R01', 'R02', 'R03', 'R04')),
    CONSTRAINT ck_simulacion_valoracion CHECK (
        (codigo_resultado IN ('A00', 'A01') AND fecha_valoracion IS NOT NULL)
        OR (codigo_resultado NOT IN ('A00', 'A01') AND fecha_valoracion IS NULL AND monto_aprobado = 0))
);
