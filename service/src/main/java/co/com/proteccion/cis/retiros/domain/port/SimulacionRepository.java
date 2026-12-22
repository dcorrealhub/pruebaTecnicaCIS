package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

import java.util.Optional;
import java.util.UUID;

/** Puerto de persistencia de simulaciones (solo inserción y lectura: son inmutables). */
public interface SimulacionRepository {

    void guardar(Simulacion simulacion);

    Optional<Simulacion> buscarPorId(UUID id);
}
