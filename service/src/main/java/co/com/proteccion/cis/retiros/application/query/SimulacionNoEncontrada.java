package co.com.proteccion.cis.retiros.application.query;

import java.util.UUID;

/** RN-13: no hay una simulación guardada con ese identificador. Equivale a R99. */
public class SimulacionNoEncontrada extends RuntimeException {

    public SimulacionNoEncontrada(UUID id) {
        super("No existe la simulación " + id);
    }
}
