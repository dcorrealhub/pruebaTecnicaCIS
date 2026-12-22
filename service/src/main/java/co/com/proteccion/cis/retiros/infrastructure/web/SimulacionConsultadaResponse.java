package co.com.proteccion.cis.retiros.infrastructure.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRegistrada;

/** Respuesta de la consulta. */
public record SimulacionConsultadaResponse(
        UUID id,
        LocalDate fechaRadicacion,
        String motivo,
        String codigoResultado,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion) {

    static SimulacionConsultadaResponse de(SimulacionRegistrada simulacion) {
        var resultado = simulacion.resultado();
        return new SimulacionConsultadaResponse(simulacion.id(), simulacion.fechaRadicacion(), simulacion.motivo(),
                resultado.codigo().name(), resultado.montoAprobado(), resultado.fechaValoracion().orElse(null));
    }
}
