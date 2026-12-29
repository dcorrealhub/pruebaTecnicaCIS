package co.com.proteccion.cis.retiros.domain.port;

import java.util.Optional;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

/** Puerto de lectura de simulaciones. */
public interface ConsultaSimulaciones {

    Optional<Simulacion> buscar(UUID id);
}
