package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import java.util.Optional;
import java.util.UUID;

/** Lado de lectura: busca una simulación guardada (RN-13). */
public interface ConsultaSimulaciones {

    Optional<Simulacion> buscar(UUID id);
}
