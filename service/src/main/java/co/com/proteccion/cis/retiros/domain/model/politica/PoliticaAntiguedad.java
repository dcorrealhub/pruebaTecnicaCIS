package co.com.proteccion.cis.retiros.domain.model.politica;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Cómo se cuentan los meses de afiliación en RN-05 (contradicción D-04). */
public enum PoliticaAntiguedad {

    /** RPG: resta años y meses e ignora el día. */
    MES_CALENDARIO {
        @Override
        public long meses(LocalDate afiliacion, LocalDate radicacion) {
            return (radicacion.getYear() - afiliacion.getYear()) * 12L
                    + (radicacion.getMonthValue() - afiliacion.getMonthValue());
        }
    },

    /** Solo meses completos. Quien se afilió un 29 de febrero cumple el año el 1 de marzo. */
    FECHA_EXACTA {
        @Override
        public long meses(LocalDate afiliacion, LocalDate radicacion) {
            return ChronoUnit.MONTHS.between(afiliacion, radicacion);
        }
    };

    public abstract long meses(LocalDate afiliacion, LocalDate radicacion);
}
