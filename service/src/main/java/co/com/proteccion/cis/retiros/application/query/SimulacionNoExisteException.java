package co.com.proteccion.cis.retiros.application.query;

/** No hay una simulación con el id consultado (código R99 del legado). */
public class SimulacionNoExisteException extends RuntimeException {

    public SimulacionNoExisteException() {
        super("La simulación no existe.");
    }
}
