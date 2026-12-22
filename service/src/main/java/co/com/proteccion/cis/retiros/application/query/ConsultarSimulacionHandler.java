package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;

import java.util.Optional;

/** Lee el resultado guardado; no recalcula. */
public class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones simulaciones;

    public ConsultarSimulacionHandler(ConsultaSimulaciones simulaciones) {
        this.simulaciones = simulaciones;
    }

    public Optional<ResultadoSimulacion> ejecutar(ConsultarSimulacionQuery consulta) {
        return simulaciones.buscarResultado(consulta.id());
    }
}
