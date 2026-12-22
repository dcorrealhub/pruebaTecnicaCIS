package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;

import java.util.UUID;

/**
 * Ejecuta la simulación y la guarda, también cuando el resultado es un rechazo, como hace el legado.
 */
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final RegistroSimulaciones registro;

    public SimularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro) {
        this.simulador = simulador;
        this.registro = registro;
    }

    /**
     * @return identificador de la simulación; el resultado se obtiene con la consulta
     */
    public UUID manejar(SimularRetiroCommand comando) {
        var simulacion = new Simulacion(
                UUID.randomUUID(), comando.solicitud(), simulador.simular(comando.solicitud()));
        registro.guardar(simulacion);
        return simulacion.id();
    }
}
