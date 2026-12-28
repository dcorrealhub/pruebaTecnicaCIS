package co.com.proteccion.cis.retiros.application.query;

import java.util.UUID;

/**
 * Consulta de una simulación por su identificador de recurso.
 */
public record ConsultarSimulacionQuery(UUID id) {
}
