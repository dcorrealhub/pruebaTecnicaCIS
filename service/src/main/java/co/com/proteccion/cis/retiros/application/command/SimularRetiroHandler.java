package co.com.proteccion.cis.retiros.application.command;

import java.util.UUID;
import java.util.function.Supplier;

import co.com.proteccion.cis.retiros.application.seguridad.AccesoDenegadoException;
import co.com.proteccion.cis.retiros.application.seguridad.Permiso;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.RegistroSimulaciones;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;

/** Calcula la simulación y la guarda. También guarda los rechazos de negocio, como el legado. */
public final class SimularRetiroHandler {

    private final SimuladorRetiro simulador;
    private final RegistroSimulaciones registro;
    private final Supplier<UUID> generadorId;

    /** @param generadorId debe producir identificadores aleatorios (SEG-05) */
    public SimularRetiroHandler(
            SimuladorRetiro simulador, RegistroSimulaciones registro, Supplier<UUID> generadorId) {
        this.simulador = simulador;
        this.registro = registro;
        this.generadorId = generadorId;
    }

    public Simulacion ejecutar(SimularRetiroCommand comando) {
        if (!comando.usuario().perfil().permite(Permiso.SIMULAR)) {
            throw new AccesoDenegadoException();
        }
        Simulacion simulacion = new Simulacion(
                generadorId.get(),
                comando.usuario().nombre(),
                comando.solicitud(),
                simulador.simular(comando.solicitud()));
        registro.guardar(simulacion);
        return simulacion;
    }
}
