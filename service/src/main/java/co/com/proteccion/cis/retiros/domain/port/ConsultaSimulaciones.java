package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.SimulacionVista;
import java.util.Optional;
import java.util.UUID;

/** Puerto de lectura. */
public interface ConsultaSimulaciones {

    Optional<SimulacionVista> buscar(UUID id);
}
