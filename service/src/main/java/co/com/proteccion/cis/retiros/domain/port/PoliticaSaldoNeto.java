package co.com.proteccion.cis.retiros.domain.port;

import java.math.BigDecimal;

/** Calcula el saldo sobre el que se puede retirar. Un resultado menor o igual a cero significa sin saldo. */
@FunctionalInterface
public interface PoliticaSaldoNeto {

    BigDecimal calcular(BigDecimal saldoDisponible, BigDecimal valorEmbargos);
}
