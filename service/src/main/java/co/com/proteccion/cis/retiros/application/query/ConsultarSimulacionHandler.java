package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;

/**
 * Lee una simulación guardada, sin efectos secundarios.
 */
public class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones consulta;

    public ConsultarSimulacionHandler(ConsultaSimulaciones consulta) {
        this.consulta = consulta;
    }

    /**
     * @throws SimulacionNoEncontradaException si no existe
     */
    public Simulacion manejar(ConsultarSimulacionQuery query) {
        return consulta.buscarPorId(query.id()).orElseThrow(SimulacionNoEncontradaException::new);
    }
}
