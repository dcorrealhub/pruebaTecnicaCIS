package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Lado de escritura. Está separado de la lectura para que una consulta no pueda escribir (CQRS). */
public interface RegistroSimulaciones {

    void guardar(Simulacion simulacion);
}
