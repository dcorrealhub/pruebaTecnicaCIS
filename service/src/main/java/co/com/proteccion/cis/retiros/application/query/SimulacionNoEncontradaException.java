package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;

/** La simulación consultada no existe. Equivale al código R99 del legado. */
public class SimulacionNoEncontradaException extends RuntimeException {

    public SimulacionNoEncontradaException() {
        super("La simulación no existe");
    }

    public CodigoResultado codigo() {
        return CodigoResultado.R99;
    }
}
