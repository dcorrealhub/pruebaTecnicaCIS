package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.SimulacionGuardada;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepositorioPort;

/**
 * Handler del lado de lectura (CQRS). Sin efectos secundarios ni anotaciones de Spring,
 * igual que el handler de comando — ver infrastructure/config para su registro como bean.
 */
public class ObtenerSimulacionQueryHandler {

    private final SimulacionRepositorioPort repositorio;

    public ObtenerSimulacionQueryHandler(SimulacionRepositorioPort repositorio) {
        this.repositorio = repositorio;
    }

    public SimulacionGuardada ejecutar(ObtenerSimulacionQuery consulta) {
        return repositorio.buscarPorId(consulta.id())
                .orElseThrow(() -> new SimulacionNoEncontradaException(consulta.id()));
    }
}
