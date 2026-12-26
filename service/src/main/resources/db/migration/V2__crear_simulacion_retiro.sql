-- Simulaciones con su entrada y su resultado (spec: RN-15, C-12 y C-13).
-- Sin restricción en motivo ni en montos negativos: los rechazos también se guardan
-- y el legado produce montos negativos con matrícula negativa.
CREATE TABLE simulacion_retiro (
    id                uuid                     PRIMARY KEY,
    fecha_radicacion  date                     NOT NULL,
    motivo            varchar(2)               NOT NULL,
    fecha_afiliacion  date                     NOT NULL,
    saldo_disponible  numeric(15, 2)           NOT NULL,
    valor_embargos    numeric(15, 2)           NOT NULL,
    valor_matricula   numeric(13, 0)           NOT NULL,
    monto_solicitado  numeric(13, 0)           NOT NULL,
    codigo_resultado  varchar(3)               NOT NULL,
    monto_aprobado    numeric(13, 0)           NOT NULL,
    fecha_valoracion  date,
    creada_en         timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT ck_simulacion_retiro_resultado CHECK (
        (codigo_resultado IN ('A00', 'A01') AND fecha_valoracion IS NOT NULL)
        OR (codigo_resultado IN ('R01', 'R02', 'R03', 'R04')
            AND fecha_valoracion IS NULL AND monto_aprobado = 0)
    )
);
