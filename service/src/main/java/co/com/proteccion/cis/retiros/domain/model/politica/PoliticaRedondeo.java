package co.com.proteccion.cis.retiros.domain.model.politica;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cómo se lleva el máximo a pesos enteros en RN-04 (contradicción D-03). */
public enum PoliticaRedondeo {

    /** RPG: asignar a {@code packed(13:0)} descarta los decimales. */
    TRUNCAR(RoundingMode.DOWN),

    /** Documento funcional: al peso más cercano; 50 centavos suben. */
    PESO_CERCANO(RoundingMode.HALF_UP);

    private final RoundingMode modo;

    PoliticaRedondeo(RoundingMode modo) {
        this.modo = modo;
    }

    public BigDecimal aPesos(BigDecimal valor) {
        return valor.setScale(0, modo);
    }
}
