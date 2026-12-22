package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDate;
import java.time.temporal.ChronoField;

/**
 * Antigüedad mínima de afiliación (RN-06).
 */
final class AntiguedadAfiliacion {

    private static final int MESES_MINIMOS = 12;

    private AntiguedadAfiliacion() {
    }

    /**
     * Resta meses calendario sin mirar el día, como el legado. {@code ChronoUnit.MONTHS} no sirve porque
     * cuenta meses completos. Se conserva por paridad (deuda DT-02).
     */
    static boolean cumpleMinimo(LocalDate afiliacion, LocalDate radicacion) {
        long meses = radicacion.getLong(ChronoField.PROLEPTIC_MONTH)
                - afiliacion.getLong(ChronoField.PROLEPTIC_MONTH);
        return meses >= MESES_MINIMOS;
    }
}
