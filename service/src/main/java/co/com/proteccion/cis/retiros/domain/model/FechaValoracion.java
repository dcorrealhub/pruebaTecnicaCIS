package co.com.proteccion.cis.retiros.domain.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.function.Predicate;

/** RN-08: después del día de corte se valora el siguiente día hábil. */
final class FechaValoracion {

    private static final int DIA_CORTE = 25;

    private FechaValoracion() {
    }

    static LocalDate calcular(LocalDate fechaRadicacion, Predicate<LocalDate> esFestivo) {
        if (fechaRadicacion.getDayOfMonth() <= DIA_CORTE) {
            return fechaRadicacion;
        }
        LocalDate fecha = fechaRadicacion.plusDays(1);
        while (esFinDeSemana(fecha) || esFestivo.test(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    private static boolean esFinDeSemana(LocalDate fecha) {
        return fecha.getDayOfWeek() == DayOfWeek.SATURDAY || fecha.getDayOfWeek() == DayOfWeek.SUNDAY;
    }
}
