package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Escritura de simulaciones. */
public interface RegistroSimulaciones {

    void guardar(Simulacion simulacion);
}
