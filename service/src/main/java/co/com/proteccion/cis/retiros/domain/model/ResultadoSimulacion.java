package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Resultado de una simulación. Un rechazo no tiene monto aprobado ni fecha de valoración (RN-13).
 */
public record ResultadoSimulacion(
        CodigoResultado codigo, BigDecimal montoAprobado, Optional<LocalDate> fechaValoracion) {

    public ResultadoSimulacion {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(montoAprobado, "montoAprobado");
        Objects.requireNonNull(fechaValoracion, "fechaValoracion");
    }

    public static ResultadoSimulacion rechazado(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, Optional.empty());
    }

    public static ResultadoSimulacion aprobado(
            CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {
        return new ResultadoSimulacion(codigo, montoAprobado, Optional.of(fechaValoracion));
    }
}
