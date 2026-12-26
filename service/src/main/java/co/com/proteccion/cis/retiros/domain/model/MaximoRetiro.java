package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** RN-05: el máximo es el 90% del saldo neto, truncado al peso como en el legado. */
public final class MaximoRetiro {

    private static final BigDecimal PORCENTAJE = new BigDecimal("0.90");
    private static final RoundingMode REDONDEO = RoundingMode.DOWN;

    private MaximoRetiro() {
    }

    public static BigDecimal sobre(SaldoNeto neto) {
        return neto.valor().multiply(PORCENTAJE).setScale(0, REDONDEO);
    }
}
