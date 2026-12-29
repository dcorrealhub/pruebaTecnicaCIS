CREATE TABLE auditoria_simulacion (
    id               BIGSERIAL PRIMARY KEY,
    id_simulacion    VARCHAR(40),
    numero_documento VARCHAR(20),
    motivo           VARCHAR(2),
    codigo_resultado VARCHAR(10),
    monto_aprobado   DOUBLE PRECISION,
    evento           VARCHAR(40),
    fecha_evento     TIMESTAMP
);
