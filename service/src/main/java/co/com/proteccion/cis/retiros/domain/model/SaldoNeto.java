package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Saldo después de embargos (RN-03) y máximo que permite retirar (RN-04). */
record SaldoNeto(BigDecimal valor) {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");

    /** D3, pendiente del panel: el legado trunca. HALF_UP redondearía al peso más cercano. */
    private static final RoundingMode REDONDEO = RoundingMode.DOWN;

    /** D1, pendiente del panel: el legado usa el valor absoluto de esta resta. */
    static SaldoNeto de(SolicitudRetiro solicitud) {
        return new SaldoNeto(solicitud.saldoDisponible().subtract(solicitud.valorEmbargos()));
    }

    boolean agotado() {
        return valor.signum() <= 0;
    }

    BigDecimal maximoRetiro() {
        return valor.multiply(PORCENTAJE_MAXIMO).setScale(0, REDONDEO);
    }
}
