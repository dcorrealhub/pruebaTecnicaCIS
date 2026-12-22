package co.com.proteccion.cis.retiros.application.query;

import java.util.UUID;

/**
 * Equivalente en el microservicio al R99 del legado ("solicitud no existe"), pero para la
 * consulta por id, no para el comando de simulación — ver spec/spec.md, "Modelo de datos".
 */
public class SimulacionNoEncontradaException extends RuntimeException {

    public SimulacionNoEncontradaException(UUID id) {
        super("No existe una simulación con id " + id);
    }
}
