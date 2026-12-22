package co.com.proteccion.cis.retiros.application.query;

/** Consulta una simulación guardada. Nunca modifica estado. */
public class ConsultarSimulacionHandler {

    private final LectorSimulaciones lector;

    public ConsultarSimulacionHandler(LectorSimulaciones lector) {
        this.lector = lector;
    }

    public SimulacionDetalle ejecutar(ConsultarSimulacionQuery consulta) {
        return lector.buscarPorId(consulta.id()).orElseThrow(SimulacionNoEncontradaException::new);
    }
}
