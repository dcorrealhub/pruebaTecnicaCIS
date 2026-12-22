package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Resultado de una simulación. En un rechazo el monto es 0 y la fecha de valoración es {@code null} (RN-11). */
public record ResultadoSimulacion(CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {

    public ResultadoSimulacion {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(montoAprobado, "montoAprobado");
        if (codigo.esAprobacion() != (fechaValoracion != null)) {
            throw new IllegalArgumentException("Solo una aprobación tiene fecha de valoración");
        }
        if (montoAprobado.signum() < 0 || !codigo.esAprobacion() && montoAprobado.signum() != 0) {
            throw new IllegalArgumentException("Monto aprobado incoherente con el código");
        }
    }

    /** Aprobación total si se concede lo solicitado; parcial si es menos (RN-08). */
    public static ResultadoSimulacion aprobado(BigDecimal solicitado, BigDecimal aprobado, LocalDate fechaValoracion) {
        CodigoResultado codigo = aprobado.compareTo(solicitado) == 0 ? CodigoResultado.A00 : CodigoResultado.A01;
        return new ResultadoSimulacion(codigo, aprobado, fechaValoracion);
    }

    public static ResultadoSimulacion rechazado(CodigoResultado codigo) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null);
    }
}
