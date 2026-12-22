package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Almacén de simulaciones para el lado de escritura. */
@FunctionalInterface
public interface RepositorioSimulaciones {

    void guardar(Simulacion simulacion);
}
