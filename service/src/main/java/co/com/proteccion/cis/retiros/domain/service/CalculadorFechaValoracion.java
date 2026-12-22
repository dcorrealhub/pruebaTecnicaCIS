package co.com.proteccion.cis.retiros.domain.service;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.time.DayOfWeek;
import java.time.LocalDate;

/** Calcula la fecha de valoración a partir de la fecha de radicación (RN-09 y RN-10). */
public final class CalculadorFechaValoracion {

    private static final int DIA_CORTE = 25;

    private final CalendarioFestivos festivos;

    public CalculadorFechaValoracion(CalendarioFestivos festivos) {
        this.festivos = festivos;
    }

    public LocalDate calcular(LocalDate radicacion) {
        if (radicacion.getDayOfMonth() <= DIA_CORTE) {
            return radicacion;
        }
        LocalDate fecha = radicacion.plusDays(1);
        while (!esHabil(fecha)) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    private boolean esHabil(LocalDate fecha) {
        return fecha.getDayOfWeek() != DayOfWeek.SATURDAY
                && fecha.getDayOfWeek() != DayOfWeek.SUNDAY
                && !festivos.esFestivo(fecha);
    }
}
