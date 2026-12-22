package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionGuardada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiroParcial;

import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de persistencia de simulaciones. El comando usa {@link #guardar} y la consulta
 * usa {@link #buscarPorId} — mismo puerto, usado desde lados opuestos del CQRS para no
 * duplicar el contrato de acceso a un mismo recurso.
 */
public interface SimulacionRepositorioPort {

    void guardar(UUID id, SolicitudRetiroParcial solicitud, ResultadoSimulacion resultado);

    Optional<SimulacionGuardada> buscarPorId(UUID id);
}
