package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Lado de escritura: guarda simulaciones nuevas (RN-15). */
public interface RepositorioSimulaciones {

    void guardar(Simulacion simulacion);
}
