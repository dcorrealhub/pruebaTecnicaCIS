package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.SimulacionConsultada;
import java.util.Optional;
import java.util.UUID;

/** Lado de lectura: busca una simulación guardada (RN-01). */
public interface ConsultaSimulaciones {

    Optional<SimulacionConsultada> buscar(UUID id);
}
