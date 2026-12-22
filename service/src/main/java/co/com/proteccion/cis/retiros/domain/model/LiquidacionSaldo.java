package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Saldo neto y máximo a retirar (RN-03 y RN-05).
 */
final class LiquidacionSaldo {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");
    private static final int DECIMALES_PESOS = 0;

    private LiquidacionSaldo() {
    }

    /**
     * El legado usa valor absoluto, así que un embargo mayor que el saldo queda como saldo a favor.
     * Se conserva por paridad (deuda DT-01).
     */
    static BigDecimal neto(BigDecimal saldo, BigDecimal embargos) {
        return saldo.subtract(embargos).abs();
    }

    /** El RPG asigna a un campo sin decimales y sin redondeo; por eso se trunca (deuda DT-04). */
    static BigDecimal maximo(BigDecimal neto) {
        return neto.multiply(PORCENTAJE_MAXIMO).setScale(DECIMALES_PESOS, RoundingMode.DOWN);
    }
}
