package co.com.proteccion.cis.retiros.application.query;

import java.util.Optional;
import java.util.UUID;

/** Puerto de lectura. Es independiente del repositorio de escritura. */
@FunctionalInterface
public interface LectorSimulaciones {

    Optional<SimulacionDetalle> buscarPorId(UUID id);
}
