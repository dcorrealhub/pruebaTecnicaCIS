package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.time.Clock;
import java.util.UUID;

/** Evalúa la solicitud y guarda el resultado, sea aprobación o rechazo (RN-13). */
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final CalendarioFestivos calendario;
    private final RegistroSimulaciones registro;
    private final Clock reloj;

    public SimularRetiroHandler(SimuladorRetiro simulador, CalendarioFestivos calendario,
                                RegistroSimulaciones registro, Clock reloj) {
        this.simulador = simulador;
        this.calendario = calendario;
        this.registro = registro;
        this.reloj = reloj;
    }

    public Simulacion manejar(SimularRetiroCommand comando) {
        ResultadoSimulacion resultado = simulador.simular(comando.solicitud(), calendario.vigente());
        Simulacion simulacion = new Simulacion(UUID.randomUUID(), comando.solicitud(), resultado, reloj.instant());
        registro.guardar(simulacion);
        return simulacion;
    }
}
