package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Salida de la simulación. No repite saldo ni embargos para no exponer más datos de los necesarios. */
record SimulacionResponse(
        UUID id,
        String codigoResultado,
        String descripcion,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion) {

    static SimulacionResponse desde(Simulacion simulacion) {
        ResultadoSimulacion resultado = simulacion.resultado();
        return new SimulacionResponse(simulacion.id(), resultado.codigo().name(), resultado.codigo().descripcion(),
                resultado.montoAprobado(), resultado.fechaValoracion());
    }
}
