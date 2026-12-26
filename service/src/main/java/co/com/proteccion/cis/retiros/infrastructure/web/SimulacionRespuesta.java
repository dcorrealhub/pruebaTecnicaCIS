package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionConsultada;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Cuerpo del 201 y del 200 (spec 10.3). No repite los datos de entrada (C-7). */
public record SimulacionRespuesta(
        UUID id, String codigoResultado, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    static SimulacionRespuesta de(Simulacion simulacion) {
        ResultadoSimulacion resultado = simulacion.resultado();
        return new SimulacionRespuesta(simulacion.id(), resultado.codigo().name(),
                resultado.montoAprobado(), resultado.fechaValoracion());
    }

    static SimulacionRespuesta de(SimulacionConsultada simulacion) {
        return new SimulacionRespuesta(simulacion.id(), simulacion.codigo().name(),
                simulacion.montoAprobado(), simulacion.fechaValoracion());
    }

    /** Solo id y código: un log accidental no debe exponer el monto ni la fecha. */
    @Override
    public String toString() {
        return "SimulacionRespuesta[id=" + id + ", codigo=" + codigoResultado + "]";
    }
}
