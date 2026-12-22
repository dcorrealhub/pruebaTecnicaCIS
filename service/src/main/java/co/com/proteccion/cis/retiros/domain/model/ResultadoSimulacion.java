package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Resultado de la simulación (equivalente a RSCODRES / RSMONAPR / RSFECVAL).
 * En los rechazos el monto es 0 y no hay fecha de valoración (el legado grababa 0001-01-01).
 */
public record ResultadoSimulacion(CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    public ResultadoSimulacion {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(montoAprobado, "montoAprobado");
        if (codigo.esAprobacion() && fechaValoracion == null) {
            throw new IllegalArgumentException("Una aprobación requiere fecha de valoración");
        }
    }

    public static ResultadoSimulacion rechazo(CodigoResultado codigo) {
        if (codigo.esAprobacion()) {
            throw new IllegalArgumentException(codigo + " no es un código de rechazo");
        }
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }
}
