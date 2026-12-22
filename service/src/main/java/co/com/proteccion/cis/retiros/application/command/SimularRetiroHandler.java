package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Simula el retiro y guarda el resultado, sea aprobación o rechazo. Si la simulación falla, no guarda nada. */
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final RepositorioSimulaciones repositorio;
    private final Clock reloj;

    public SimularRetiroHandler(SimuladorRetiro simulador, RepositorioSimulaciones repositorio, Clock reloj) {
        this.simulador = simulador;
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    public Simulacion ejecutar(SimularRetiroCommand comando) {
        // PostgreSQL guarda microsegundos: se trunca para que lo devuelto sea igual a lo guardado.
        Simulacion simulacion = new Simulacion(UUID.randomUUID(), comando.solicitud(),
                simulador.simular(comando.solicitud()), reloj.instant().truncatedTo(ChronoUnit.MICROS));
        repositorio.guardar(simulacion);
        return simulacion;
    }
}
