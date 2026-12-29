package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Puerto de escritura. Solo lo usa el lado de comandos. */
public interface RegistroSimulaciones {

    void guardar(Simulacion simulacion);
}
