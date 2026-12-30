CREATE TABLE solicitudes (
    id_solicitud varchar(10) PRIMARY KEY CHECK (id_solicitud <> '' AND id_solicitud = trim(id_solicitud)),
    fecha_radicacion date NOT NULL,
    motivo varchar(2) NOT NULL,
    fecha_afiliacion date NOT NULL,
    saldo_disponible numeric(15,2) NOT NULL,
    valor_embargos numeric(15,2) NOT NULL,
    valor_matricula numeric(13,0) NOT NULL,
    monto_solicitado numeric(13,0) NOT NULL,
    codigo varchar(3),
    monto_aprobado numeric(13,0),
    fecha_valoracion date,
    CHECK ((codigo IS NULL AND monto_aprobado IS NULL AND fecha_valoracion IS NULL)
        OR (codigo IS NOT NULL AND codigo IN ('A00','A01','R04','R01','R03','R02')
            AND monto_aprobado IS NOT NULL AND fecha_valoracion IS NOT NULL))
);
