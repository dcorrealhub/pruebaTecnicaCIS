package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;

import java.util.Optional;
import java.util.UUID;

/** Lectura de resultados guardados. No expone la solicitud: la consulta no la necesita. */
public interface ConsultaSimulaciones {

    Optional<ResultadoSimulacion> buscarResultado(UUID id);
}
