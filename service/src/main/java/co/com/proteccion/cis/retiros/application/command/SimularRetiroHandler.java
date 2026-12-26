package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import java.util.UUID;
import java.util.function.Supplier;

/** Simula un retiro y lo guarda, también cuando se rechaza (RN-15). Cada llamada crea una simulación (C-6). */
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final RepositorioSimulaciones repositorio;
    private final Supplier<UUID> generadorId;

    public SimularRetiroHandler(
            SimuladorRetiro simulador, RepositorioSimulaciones repositorio, Supplier<UUID> generadorId) {
        this.simulador = simulador;
        this.repositorio = repositorio;
        this.generadorId = generadorId;
    }

    public Simulacion ejecutar(SolicitudRetiro solicitud) {
        // Si el cálculo no tiene resultado (C-3, C-8), la excepción sale de aquí y no se guarda nada.
        ResultadoSimulacion resultado = simulador.simular(solicitud);
        Simulacion simulacion = new Simulacion(generadorId.get(), solicitud, resultado);
        repositorio.guardar(simulacion);
        return simulacion;
    }
}
