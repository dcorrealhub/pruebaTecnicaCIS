-- Cada POST con respuesta 201 crea una fila, también en los rechazos (spec, sección 2).
CREATE TABLE simulacion_retiro (
    id                uuid                     NOT NULL PRIMARY KEY,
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
    creado_en         timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
