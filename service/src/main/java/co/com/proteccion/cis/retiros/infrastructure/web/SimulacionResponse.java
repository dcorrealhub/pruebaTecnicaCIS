package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Resultado, igual en el POST y en el GET. */
record SimulacionResponse(UUID id, String codigoResultado, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    static SimulacionResponse de(UUID id, ResultadoSimulacion resultado) {
        return new SimulacionResponse(id, resultado.codigoResultado().name(), resultado.montoAprobado(),
                resultado.fechaValoracion());
    }

    /** Spring escribe este texto en DEBUG al enviar la respuesta. */
    @Override
    public String toString() {
        return "SimulacionResponse[id=" + id + ", codigoResultado=" + codigoResultado + "]";
    }
}
