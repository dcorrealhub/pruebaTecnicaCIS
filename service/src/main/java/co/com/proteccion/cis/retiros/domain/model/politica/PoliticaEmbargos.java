package co.com.proteccion.cis.retiros.domain.model.politica;

import java.math.BigDecimal;

/** Cómo se obtiene el saldo neto de embargos en RN-03 (contradicción D-01). */
public enum PoliticaEmbargos {

    /** Documento funcional: el neto puede quedar negativo y entonces se rechaza. */
    RECHAZAR {
        @Override
        public BigDecimal neto(BigDecimal saldo, BigDecimal embargos) {
            return saldo.subtract(embargos);
        }
    },

    /** RPG: {@code %abs(SOSALDO - SOEMBARG)}, que vuelve positivo un neto negativo. */
    LEGADO {
        @Override
        public BigDecimal neto(BigDecimal saldo, BigDecimal embargos) {
            return saldo.subtract(embargos).abs();
        }
    };

    public abstract BigDecimal neto(BigDecimal saldo, BigDecimal embargos);
}
