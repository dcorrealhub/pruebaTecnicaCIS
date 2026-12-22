package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Resultado de una simulación.
 *
 * @param fechaValoracion {@code null} solo en los rechazos (RN-09)
 */
public record ResultadoSimulacion(CodigoResultado codigoResultado, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    public ResultadoSimulacion {
        Objects.requireNonNull(codigoResultado, "codigoResultado");
        Objects.requireNonNull(montoAprobado, "montoAprobado");
        if (codigoResultado.esRechazo() != (fechaValoracion == null)) {
            throw new IllegalArgumentException("solo los rechazos carecen de fecha de valoración");
        }
        if (codigoResultado.esRechazo() && montoAprobado.signum() != 0) {
            throw new IllegalArgumentException("un rechazo no aprueba monto");
        }
    }

    /** Sin monto: este texto puede terminar en un log. */
    @Override
    public String toString() {
        return "ResultadoSimulacion[codigoResultado=" + codigoResultado + "]";
    }

    /** RN-09: todo rechazo lleva monto 0 y no lleva fecha. */
    static ResultadoSimulacion rechazado(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }
}
