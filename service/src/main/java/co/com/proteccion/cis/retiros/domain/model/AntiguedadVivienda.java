package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/** RN-06: 12 meses calendario entre afiliación y radicación. El día no cuenta, como en el legado. */
public final class AntiguedadVivienda {

    private static final long MESES_MINIMOS = 12;

    private AntiguedadVivienda() {
    }

    public static boolean cumple(LocalDate afiliacion, LocalDate radicacion) {
        return ChronoUnit.MONTHS.between(YearMonth.from(afiliacion), YearMonth.from(radicacion)) >= MESES_MINIMOS;
    }
}
