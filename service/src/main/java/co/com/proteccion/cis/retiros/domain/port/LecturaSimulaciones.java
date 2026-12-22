package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

import java.util.Optional;
import java.util.UUID;

/** Lado de lectura. */
public interface LecturaSimulaciones {

    Optional<Simulacion> buscarPorId(UUID id);
}
