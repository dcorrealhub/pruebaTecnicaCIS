package co.com.proteccion.cis.retiros.application.query;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRegistrada;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;

/** Caso de uso de lectura, sin efectos secundarios. */
public final class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones consulta;

    public ConsultarSimulacionHandler(ConsultaSimulaciones consulta) {
        this.consulta = Objects.requireNonNull(consulta, "consulta");
    }

    public Optional<SimulacionRegistrada> ejecutar(UUID id) {
        return consulta.buscarPorId(id);
    }
}
