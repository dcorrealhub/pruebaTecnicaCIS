package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Simula y persiste el resultado, aprobado o rechazado. */
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final RegistroSimulaciones registro;
    private final Clock reloj;

    public SimularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro, Clock reloj) {
        this.simulador = simulador;
        this.registro = registro;
        this.reloj = reloj;
    }

    public Simulacion ejecutar(SimularRetiroCommand command) {
        SolicitudRetiro solicitud = command.solicitud();
        ResultadoSimulacion resultado = simulador.simular(solicitud);
        Simulacion simulacion = new Simulacion(
                UUID.randomUUID(),
                solicitud.fechaRadicacion(),
                solicitud.motivo(),
                solicitud.montoSolicitado(),
                resultado,
                // Precisión de PostgreSQL: así lo devuelto coincide con lo consultado.
                reloj.instant().truncatedTo(ChronoUnit.MICROS));
        registro.guardar(simulacion);
        return simulacion;
    }
}
