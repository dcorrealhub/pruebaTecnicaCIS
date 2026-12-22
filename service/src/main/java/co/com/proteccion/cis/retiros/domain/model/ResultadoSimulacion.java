package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Resultado de una simulación. Los rechazos tienen monto cero y no tienen fecha de valoración (RN-11). */
public record ResultadoSimulacion(
        CodigoResultado codigo, BigDecimal montoAprobado, Optional<LocalDate> fechaValoracion) {

    public ResultadoSimulacion {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(montoAprobado, "montoAprobado");
        Objects.requireNonNull(fechaValoracion, "fechaValoracion");
    }

    static ResultadoSimulacion rechazo(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, Optional.empty());
    }

    /** Omite el monto para que no llegue a un log por accidente. */
    @Override
    public String toString() {
        return "ResultadoSimulacion[codigo=" + codigo + "]";
    }
}
