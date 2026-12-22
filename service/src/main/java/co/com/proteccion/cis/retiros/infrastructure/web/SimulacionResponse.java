package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.Simulacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Simulación con su resultado. La fecha de valoración es nula en los rechazos.
 */
public record SimulacionResponse(
        UUID id,
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado,
        String codigoResultado,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion) {

    static SimulacionResponse desde(Simulacion simulacion) {
        var solicitud = simulacion.solicitud();
        var resultado = simulacion.resultado();
        return new SimulacionResponse(
                simulacion.id(), solicitud.fechaRadicacion(), solicitud.motivo(), solicitud.fechaAfiliacion(),
                solicitud.saldoDisponible(), solicitud.valorEmbargos(), solicitud.valorMatricula(),
                solicitud.montoSolicitado(), resultado.codigo().name(), resultado.montoAprobado(),
                resultado.fechaValoracion().orElse(null));
    }
}
