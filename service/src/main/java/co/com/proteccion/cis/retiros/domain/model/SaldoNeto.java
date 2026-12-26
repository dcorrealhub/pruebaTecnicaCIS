package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;

/**
 * RN-04: saldo disponible menos embargos. Un neto cero o negativo no permite retirar.
 * El legado usaba %abs y aprobaba con embargos mayores que el saldo (ADR-0001).
 */
public record SaldoNeto(BigDecimal valor) {

    public static SaldoNeto de(BigDecimal saldo, BigDecimal embargos) {
        return new SaldoNeto(saldo.subtract(embargos));
    }

    public boolean agotado() {
        return valor.signum() <= 0;
    }
}
