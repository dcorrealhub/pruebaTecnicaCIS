package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRetiro;

import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de lectura de simulaciones.
 */
public interface SimulacionQueryPort {
    Optional<SimulacionRetiro> buscarPorId(UUID id);
}
