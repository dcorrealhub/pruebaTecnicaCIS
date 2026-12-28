package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRetiro;
import co.com.proteccion.cis.retiros.domain.port.SimulacionQueryPort;

/**
 * Manejador de consulta; no modifica el estado.
 */
public class ConsultarSimulacionHandler {
    private final SimulacionQueryPort repositorio;

    public ConsultarSimulacionHandler(SimulacionQueryPort repositorio) {
        this.repositorio = repositorio;
    }

    public SimulacionRetiro ejecutar(ConsultarSimulacionQuery consulta) {
        return repositorio.buscarPorId(consulta.id())
                .orElseThrow(() -> new SimulacionNoEncontradaException(consulta.id()));
    }
}
