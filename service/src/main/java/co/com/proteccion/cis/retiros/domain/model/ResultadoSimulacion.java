package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resultado de una simulación. La fecha es null en los rechazos. */
public record ResultadoSimulacion(CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    /** RN-02: un rechazo conserva monto 0 y no tiene fecha. */
    public static ResultadoSimulacion rechazado(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }

    /** Solo el código: un log accidental no debe exponer el monto ni la fecha. */
    @Override
    public String toString() {
        return "ResultadoSimulacion[codigo=" + codigo + "]";
    }
}
