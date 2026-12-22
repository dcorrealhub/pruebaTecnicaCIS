package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de lectura de simulaciones.
 */
public interface ConsultaSimulaciones {

    Optional<Simulacion> buscarPorId(UUID id);
}
