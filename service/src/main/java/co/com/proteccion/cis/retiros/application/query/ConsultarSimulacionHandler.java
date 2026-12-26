package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.SimulacionConsultada;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import java.util.Optional;
import java.util.UUID;

/** Devuelve lo guardado, sin recalcular. Vacío si el id no existe (RN-01); la API lo traduce a R99. */
public class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones consulta;

    public ConsultarSimulacionHandler(ConsultaSimulaciones consulta) {
        this.consulta = consulta;
    }

    public Optional<SimulacionConsultada> ejecutar(UUID id) {
        return consulta.buscar(id);
    }
}
