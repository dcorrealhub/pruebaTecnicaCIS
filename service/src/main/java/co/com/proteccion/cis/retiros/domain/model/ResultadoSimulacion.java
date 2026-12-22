package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resultado de una simulación. La fecha de valoración es {@code null} en los rechazos (RN-16). */
public record ResultadoSimulacion(CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    static ResultadoSimulacion rechazado(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }
}
