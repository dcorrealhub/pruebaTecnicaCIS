package co.com.proteccion.cis.retiros.application.query;

import java.util.UUID;

/** Equivalente moderno de R99 (solicitud no existe). Se traduce a HTTP 404. */
public class SimulacionNoEncontradaException extends RuntimeException {

    public SimulacionNoEncontradaException(UUID id) {
        super("No existe la simulación " + id);
    }
}
