package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Resultado(CodigoResultado codigo, BigDecimal montoAprobado, LocalDate fechaValoracion) {
    public static final LocalDate CENTINELA = LocalDate.of(1, 1, 1);

    public static Resultado rechazo(CodigoResultado codigo) {
        return new Resultado(codigo, BigDecimal.ZERO, CENTINELA);
    }

    public static Resultado inexistente() {
        return new Resultado(CodigoResultado.R99, null, null);
    }
}
