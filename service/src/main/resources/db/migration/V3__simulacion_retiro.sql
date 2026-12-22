-- V2 está reservada: la usa el pull request de auditoría que sigue abierto.
CREATE TABLE simulacion_retiro (
    id               UUID           PRIMARY KEY,
    fecha_radicacion DATE           NOT NULL,
    motivo           VARCHAR(2)     NOT NULL,
    fecha_afiliacion DATE           NOT NULL,
    saldo_disponible NUMERIC(15, 2) NOT NULL,
    valor_embargos   NUMERIC(15, 2) NOT NULL,
    valor_matricula  NUMERIC(13, 0) NOT NULL,
    monto_solicitado NUMERIC(13, 0) NOT NULL,
    codigo_resultado VARCHAR(3)     NOT NULL,
    monto_aprobado   NUMERIC(13, 0) NOT NULL,
    fecha_valoracion DATE,
    creada_en        TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);
