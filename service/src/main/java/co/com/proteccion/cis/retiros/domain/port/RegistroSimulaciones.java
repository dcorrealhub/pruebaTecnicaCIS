package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Lado de escritura: guarda una simulación evaluada (RN-13). */
public interface RegistroSimulaciones {

    void guardar(Simulacion simulacion);
}
