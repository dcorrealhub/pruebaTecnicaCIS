package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRetiro;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRetiro;
import co.com.proteccion.cis.retiros.domain.port.SimulacionCommandPort;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;

import java.time.Clock;
import java.util.UUID;

/**
 * Manejador del comando de simulación.
 */
public class SimularRetiroHandler {
    private final SimuladorRetiro simulador;
    private final SimulacionCommandPort repositorio;
    private final Clock reloj;

    public SimularRetiroHandler(
            SimuladorRetiro simulador,
            SimulacionCommandPort repositorio,
            Clock reloj) {
        this.simulador = simulador;
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    public SimulacionRetiro ejecutar(SimularRetiroCommand comando) {
        return persistir(comando, simulador.simular(comando.solicitud()));
    }

    public SimulacionRetiro persistir(SimularRetiroCommand comando, ResultadoRetiro resultado) {
        var solicitud = comando.solicitud();
        var simulacion = new SimulacionRetiro(
                UUID.randomUUID(),
                solicitud,
                resultado,
                reloj.instant());
        return repositorio.guardar(simulacion);
    }
}
