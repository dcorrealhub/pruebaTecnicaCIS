package co.com.proteccion.cis.retiros.application.command;

import java.util.Objects;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiroParcial;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;

/** Caso de uso de escritura: simula y persiste, tanto aprobaciones como rechazos. */
public final class SimularRetiroHandler {

    private final SimuladorRetiroParcial simulador;
    private final RegistroSimulaciones registro;

    public SimularRetiroHandler(SimuladorRetiroParcial simulador, RegistroSimulaciones registro) {
        this.simulador = Objects.requireNonNull(simulador, "simulador");
        this.registro = Objects.requireNonNull(registro, "registro");
    }

    public Simulacion ejecutar(SolicitudRetiro solicitud) {
        var simulacion = new Simulacion(UUID.randomUUID(), solicitud, simulador.simular(solicitud));
        registro.guardar(simulacion);
        return simulacion;
    }
}
