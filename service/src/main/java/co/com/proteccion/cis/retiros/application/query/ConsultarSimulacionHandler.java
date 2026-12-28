package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.SimulacionVista;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import java.util.Optional;

public class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones consulta;

    public ConsultarSimulacionHandler(ConsultaSimulaciones consulta) {
        this.consulta = consulta;
    }

    public Optional<SimulacionVista> ejecutar(ConsultarSimulacionQuery query) {
        return consulta.buscar(query.id());
    }
}
