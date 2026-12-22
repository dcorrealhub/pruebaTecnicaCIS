package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;

import java.util.UUID;

/** Simula una solicitud y guarda el resultado, también cuando es un rechazo de negocio. */
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final CalendarioFestivos calendario;
    private final RegistroSimulaciones registro;

    public SimularRetiroHandler(SimuladorRetiro simulador, CalendarioFestivos calendario,
                                RegistroSimulaciones registro) {
        this.simulador = simulador;
        this.calendario = calendario;
        this.registro = registro;
    }

    public Simulacion ejecutar(SimularRetiroCommand comando) {
        var resultado = simulador.simular(comando.solicitud(), calendario::esFestivo);
        var simulacion = new Simulacion(UUID.randomUUID(), comando.solicitud(), resultado);
        registro.guardar(simulacion);
        return simulacion;
    }
}
