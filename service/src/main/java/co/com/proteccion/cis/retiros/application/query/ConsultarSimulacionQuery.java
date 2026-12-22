package co.com.proteccion.cis.retiros.application.query;

import java.util.UUID;

/** Consulta (lado de lectura): una simulación por id. */
public record ConsultarSimulacionQuery(UUID id) {
}
