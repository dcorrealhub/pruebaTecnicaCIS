package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;

/** Devuelve la simulación guardada; nunca recalcula (RN-13). */
public class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones simulaciones;

    public ConsultarSimulacionHandler(ConsultaSimulaciones simulaciones) {
        this.simulaciones = simulaciones;
    }

    public Simulacion manejar(ConsultarSimulacionQuery consulta) {
        return simulaciones.buscar(consulta.id()).orElseThrow(() -> new SimulacionNoEncontrada(consulta.id()));
    }
}
