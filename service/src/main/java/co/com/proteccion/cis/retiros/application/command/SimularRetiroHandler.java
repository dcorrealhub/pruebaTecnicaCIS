package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.regla.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Simula y guarda, también los rechazos. Si falta el calendario (RN-11) falla antes de guardar. */
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final RegistroSimulaciones registro;
    private final Clock reloj;

    public SimularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro, Clock reloj) {
        this.simulador = simulador;
        this.registro = registro;
        this.reloj = reloj;
    }

    public Simulacion ejecutar(SimularRetiroCommand comando) {
        var resultado = simulador.simular(comando.solicitud());
        // Microsegundos: la precisión de PostgreSQL. Así lo devuelto es igual a lo que se consulta después.
        var simulacion = new Simulacion(UUID.randomUUID(), comando.solicitud(), resultado,
                reloj.instant().truncatedTo(ChronoUnit.MICROS));
        registro.guardar(simulacion);
        return simulacion;
    }
}
