package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Resultado de una simulación y las reglas que lo explican.
 *
 * <p>Garantiza RN-10: un rechazo lleva monto 0 y no tiene fecha de valoración.
 */
public record ResultadoSimulacion(
        CodigoResultado codigo,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion,
        List<ReglaAplicada> reglasAplicadas) {

    public ResultadoSimulacion {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(montoAprobado, "montoAprobado");
        reglasAplicadas = List.copyOf(reglasAplicadas);
        if (codigo.esRechazo() && (montoAprobado.signum() != 0 || fechaValoracion != null)) {
            throw new IllegalArgumentException("RN-10: un rechazo no tiene monto ni fecha de valoración.");
        }
        if (!codigo.esRechazo() && fechaValoracion == null) {
            throw new IllegalArgumentException("Una aprobación necesita fecha de valoración.");
        }
    }

    public static ResultadoSimulacion rechazado(CodigoResultado codigo, List<ReglaAplicada> reglas) {
        return new ResultadoSimulacion(codigo, BigDecimal.ZERO, null, reglas);
    }
}
