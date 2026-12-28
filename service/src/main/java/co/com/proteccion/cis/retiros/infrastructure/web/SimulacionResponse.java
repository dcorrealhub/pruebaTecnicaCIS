package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.domain.model.SimulacionRetiro;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Representación REST de una simulación persistida.
 */
public record SimulacionResponse(
        UUID id,
        String idSolicitud,
        String codigoResultado,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion,
        Instant creadaEn) {

    public static SimulacionResponse desde(SimulacionRetiro simulacion) {
        return new SimulacionResponse(
                simulacion.id(),
                simulacion.solicitud().idSolicitud(),
                simulacion.resultado().codigo().codigo(),
                simulacion.resultado().montoAprobado(),
                simulacion.resultado().fechaValoracion(),
                simulacion.creadaEn());
    }
}
