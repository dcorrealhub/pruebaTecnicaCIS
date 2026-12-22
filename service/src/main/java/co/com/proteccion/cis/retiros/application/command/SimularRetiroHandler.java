package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.MotorSimulacion;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.SimulacionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Handler del comando. Devuelve solo el id (CQRS): la representación se obtiene por el lado de consulta.
 */
@Service
public class SimularRetiroHandler {

    private static final Logger log = LoggerFactory.getLogger(SimularRetiroHandler.class);

    private final MotorSimulacion motor;
    private final SimulacionRepository repositorio;
    private final Clock clock;

    public SimularRetiroHandler(MotorSimulacion motor, SimulacionRepository repositorio, Clock clock) {
        this.motor = motor;
        this.repositorio = repositorio;
        this.clock = clock;
    }

    @Transactional
    public UUID manejar(SimularRetiroCommand comando) {
        SolicitudRetiro solicitud = comando.aSolicitud();
        ResultadoSimulacion resultado = motor.simular(solicitud);
        Simulacion simulacion = new Simulacion(UUID.randomUUID(), solicitud, resultado, OffsetDateTime.now(clock));
        repositorio.guardar(simulacion);
        // Solo datos técnicos en el log: nada de saldos, montos ni datos del afiliado
        log.info("Simulación registrada id={} codigo={}", simulacion.id(), resultado.codigo());
        return simulacion.id();
    }
}
