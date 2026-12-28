package co.com.proteccion.cis.retiros.application.query;

import java.util.UUID;

public class SimulacionNoEncontradaException extends RuntimeException {
    public SimulacionNoEncontradaException(UUID id) {
        super("No existe la simulación " + id);
    }
}
