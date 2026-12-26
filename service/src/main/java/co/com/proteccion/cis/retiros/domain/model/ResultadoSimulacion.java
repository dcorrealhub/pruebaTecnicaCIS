package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resultado de evaluar una solicitud. La fecha de valoración es nula en los rechazos. */
public record ResultadoSimulacion(CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    /** RN-12: un rechazo no aprueba monto ni tiene fecha de valoración. */
    public static ResultadoSimulacion rechazado(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }
}
