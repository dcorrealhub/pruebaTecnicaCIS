package co.com.proteccion.cis.retiros.domain.port;

import java.util.Optional;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRegistrada;

/** Puerto de lectura. */
public interface ConsultaSimulaciones {

    Optional<SimulacionRegistrada> buscarPorId(UUID id);
}
