package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiro;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Comando: simula un retiro y guarda el resultado, también cuando es un rechazo de negocio. */
@Service
public class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final RegistroSimulaciones registro;

    public SimularRetiroHandler(SimuladorRetiro simulador, RegistroSimulaciones registro) {
        this.simulador = simulador;
        this.registro = registro;
    }

    @Transactional
    public Simulacion ejecutar(SolicitudRetiro solicitud) {
        Simulacion simulacion = new Simulacion(UUID.randomUUID(), solicitud, simulador.simular(solicitud));
        registro.guardar(simulacion);
        return simulacion;
    }
}
