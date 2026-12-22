package co.com.proteccion.cis.retiros.application.query;

/**
 * La simulación consultada no existe. Equivale al código R99 del legado.
 */
public class SimulacionNoEncontradaException extends RuntimeException {

    public SimulacionNoEncontradaException() {
        super("La simulación no existe");
    }
}
