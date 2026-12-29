package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaRedondeo;
import java.math.BigDecimal;

/** RN-04: se puede retirar hasta el 90% del saldo neto, en pesos enteros. */
final class ReglaMaximoRetiro {

    private static final BigDecimal PORCENTAJE_MAXIMO = new BigDecimal("0.90");

    private final PoliticaRedondeo politica;

    ReglaMaximoRetiro(PoliticaRedondeo politica) {
        this.politica = politica;
    }

    BigDecimal calcular(BigDecimal neto) {
        return politica.aPesos(neto.multiply(PORCENTAJE_MAXIMO));
    }

    ReglaAplicada explicar(BigDecimal maximo) {
        return ReglaAplicada.calculo("RN-04", politica,
                "El máximo a retirar es el 90% del saldo neto: " + maximo.toPlainString() + ".");
    }
}
