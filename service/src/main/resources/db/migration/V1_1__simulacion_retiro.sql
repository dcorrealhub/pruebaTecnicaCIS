-- Simulaciones de retiro parcial. Tipos equivalentes a RETCESPF.
-- La versión es 1.1 porque la rama feature/auditoria-simulaciones ya usa V2.
CREATE TABLE simulacion_retiro (
    id                UUID                     PRIMARY KEY,
    fecha_radicacion  DATE                     NOT NULL,
    motivo            VARCHAR(2)               NOT NULL,
    fecha_afiliacion  DATE                     NOT NULL,
    saldo_disponible  NUMERIC(15, 2)           NOT NULL CHECK (saldo_disponible >= 0),
    valor_embargos    NUMERIC(15, 2)           NOT NULL CHECK (valor_embargos >= 0),
    valor_matricula   NUMERIC(13, 0)           NOT NULL CHECK (valor_matricula >= 0),
    monto_solicitado  NUMERIC(13, 0)           NOT NULL,
    codigo_resultado  VARCHAR(3)               NOT NULL,
    monto_aprobado    NUMERIC(13, 0)           NOT NULL CHECK (monto_aprobado >= 0),
    fecha_valoracion  DATE,
    fecha_creacion    TIMESTAMP WITH TIME ZONE NOT NULL
);
