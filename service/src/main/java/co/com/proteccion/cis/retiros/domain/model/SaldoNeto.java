package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Saldo después de embargos (wNeto en el RPG, packed 15:2). */
public record SaldoNeto(BigDecimal valor) {

    private static final BigDecimal MAXIMO_REPRESENTABLE = new BigDecimal("9999999999999.99");
    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");

    /** C-3: un valor que no cabe en wNeto no tiene resultado del RPG que reproducir. */
    public SaldoNeto {
        if (valor.compareTo(MAXIMO_REPRESENTABLE) > 0) {
            throw new SaldoNetoFueraDeRangoException();
        }
    }

    /**
     * RN-05: valor absoluto, como en el RPG.
     * Riesgo conocido (P1, bloquea producción): queda positivo si los embargos superan
     * el saldo o si el saldo es negativo.
     */
    public static SaldoNeto calcular(BigDecimal saldoDisponible, BigDecimal valorEmbargos) {
        return new SaldoNeto(saldoDisponible.subtract(valorEmbargos).abs());
    }

    /** RN-06. */
    public boolean esCero() {
        return valor.signum() == 0;
    }

    /** RN-07: 90 % truncado a pesos enteros, sin redondear. */
    public BigDecimal maximoARetirar() {
        return valor.multiply(PORCENTAJE_MAXIMO).setScale(0, RoundingMode.DOWN);
    }
}
