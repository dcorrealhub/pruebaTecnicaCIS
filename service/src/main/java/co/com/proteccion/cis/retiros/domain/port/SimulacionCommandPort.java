package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRetiro;

/**
 * Puerto de escritura de simulaciones.
 */
public interface SimulacionCommandPort {
    SimulacionRetiro guardar(SimulacionRetiro simulacion);
}
