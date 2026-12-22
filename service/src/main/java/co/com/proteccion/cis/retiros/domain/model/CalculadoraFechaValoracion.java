package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

/**
 * Fecha de valoración según el día de corte (RN-11 y RN-12).
 */
final class CalculadoraFechaValoracion {

    private static final int DIA_CORTE = 25;
    private static final Set<DayOfWeek> FIN_DE_SEMANA = EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);

    private final CalendarioFestivos calendario;

    CalculadoraFechaValoracion(CalendarioFestivos calendario) {
        this.calendario = calendario;
    }

    LocalDate calcular(LocalDate radicacion) {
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
        return !FIN_DE_SEMANA.contains(fecha.getDayOfWeek()) && !calendario.esFestivo(fecha);
    }
}
