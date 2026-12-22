package co.com.proteccion.cis.retiros.domain.model;

import java.util.UUID;

/**
 * Una simulación ya persistida, tal como la devuelve la consulta por id.
 */
public record SimulacionGuardada(
        UUID id,
        SolicitudRetiroParcial solicitud,
        ResultadoSimulacion resultado
) {
}
