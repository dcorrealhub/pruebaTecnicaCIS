-- Simulaciones de retiro parcial. No guarda datos que identifiquen al afiliado.
CREATE TABLE simulacion (
    id                 UUID          NOT NULL PRIMARY KEY,
    fecha_radicacion   DATE          NOT NULL,
    motivo             VARCHAR(2)    NOT NULL,
    fecha_afiliacion   DATE          NOT NULL,
    saldo_disponible   NUMERIC(15,2) NOT NULL CHECK (saldo_disponible >= 0),
    valor_embargos     NUMERIC(15,2) NOT NULL CHECK (valor_embargos >= 0),
    valor_matricula    NUMERIC(13,0) NOT NULL CHECK (valor_matricula >= 0),
    monto_solicitado   NUMERIC(13,0) NOT NULL,
    codigo_resultado   VARCHAR(3)    NOT NULL,
    monto_aprobado     NUMERIC(13,0) NOT NULL,
    fecha_valoracion   DATE
);
