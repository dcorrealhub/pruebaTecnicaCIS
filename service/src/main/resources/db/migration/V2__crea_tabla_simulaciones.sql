CREATE TABLE simulaciones (
    id                UUID PRIMARY KEY,
    fecha_radicacion  DATE NOT NULL,
    motivo_solicitado VARCHAR(2) NOT NULL,
    fecha_afiliacion  DATE NOT NULL,
    saldo_disponible  NUMERIC(15, 2) NOT NULL,
    valor_embargos    NUMERIC(15, 2) NOT NULL,
    valor_matricula   BIGINT NOT NULL,
    monto_solicitado  BIGINT NOT NULL,
    codigo_resultado  VARCHAR(3) NOT NULL,
    monto_aprobado    BIGINT NOT NULL,
    fecha_valoracion  DATE,
    creado_en         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
