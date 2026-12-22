package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.RetiroParcialSimulador;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiroParcial;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepositorioPort;

import java.util.UUID;

/**
 * Handler del lado de escritura (CQRS). Sin anotaciones de Spring a propósito: se registra
 * como bean en infrastructure/config, para que application/ siga siendo independiente del
 * framework igual que domain/ (ver CLAUDE.md, "Separación de capas").
 */
public class SimularRetiroParcialCommandHandler {

    private final RetiroParcialSimulador simulador;
    private final SimulacionRepositorioPort repositorio;

    public SimularRetiroParcialCommandHandler(RetiroParcialSimulador simulador, SimulacionRepositorioPort repositorio) {
        this.simulador = simulador;
        this.repositorio = repositorio;
    }

    public SimulacionCreada ejecutar(SimularRetiroParcialCommand comando) {
        SolicitudRetiroParcial solicitud = new SolicitudRetiroParcial(
                comando.fechaRadicacion(),
                comando.motivo(),
                comando.fechaAfiliacion(),
                comando.saldoDisponible(),
                comando.valorEmbargos(),
                comando.valorMatricula(),
                comando.montoSolicitado()
        );

        ResultadoSimulacion resultado = simulador.simular(solicitud);
        UUID id = UUID.randomUUID();
        repositorio.guardar(id, solicitud, resultado);

        return new SimulacionCreada(id, resultado);
    }
}
