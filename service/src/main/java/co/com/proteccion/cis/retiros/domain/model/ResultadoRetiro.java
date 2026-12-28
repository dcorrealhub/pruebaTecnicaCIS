package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Resultado funcional. La fecha es nula cuando RETCES01 termina antes de valorarla.
 */
public record ResultadoRetiro(
        CodigoResultado codigo,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion) {
}
