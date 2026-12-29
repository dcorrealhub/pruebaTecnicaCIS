package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Resultado de la simulación. En un rechazo el monto es cero y no hay fecha de valoración. */
public record ResultadoSimulacion(CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    public ResultadoSimulacion {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(montoAprobado, "montoAprobado");
        if (codigo.esAprobado() != (fechaValoracion != null)) {
            throw new IllegalArgumentException("Solo una aprobación tiene fecha de valoración");
        }
        if (!codigo.esAprobado() && montoAprobado.signum() != 0) {
            throw new IllegalArgumentException("Un rechazo no tiene monto aprobado");
        }
    }

    /** Sin importes, para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "ResultadoSimulacion[codigo=" + codigo + ", fechaValoracion=" + fechaValoracion + "]";
    }

    public static ResultadoSimulacion rechazado(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }
}
