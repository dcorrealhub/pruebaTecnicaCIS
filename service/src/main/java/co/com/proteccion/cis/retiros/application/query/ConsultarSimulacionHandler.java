package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;

/** Devuelve la simulación tal como se guardó, sin recalcular. */
public class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones consulta;

    public ConsultarSimulacionHandler(ConsultaSimulaciones consulta) {
        this.consulta = consulta;
    }

    public Simulacion ejecutar(ConsultarSimulacionQuery query) {
        return consulta.buscarPorId(query.id()).orElseThrow(SimulacionNoExisteException::new);
    }
}
