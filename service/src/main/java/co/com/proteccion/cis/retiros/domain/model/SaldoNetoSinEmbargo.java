package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;

import co.com.proteccion.cis.retiros.domain.port.PoliticaSaldoNeto;

/**
 * Política de producción (D-01): el dinero embargado nunca es retirable. El legado usa el valor absoluto
 * y por eso aprueba cuando el embargo supera el saldo.
 */
public final class SaldoNetoSinEmbargo implements PoliticaSaldoNeto {

    @Override
    public BigDecimal calcular(BigDecimal saldoDisponible, BigDecimal valorEmbargos) {
        return saldoDisponible.subtract(valorEmbargos);
    }
}
