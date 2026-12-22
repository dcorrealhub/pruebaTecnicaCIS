package co.com.proteccion.cis.retiros.domain.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;

import co.com.proteccion.cis.retiros.domain.port.Calendario;

/** Fecha de valoración (RN-12 y RN-13). */
public final class CalculadoraFechaValoracion {

    private static final int DIA_CORTE = 25;

    private final Calendario calendario;

    public CalculadoraFechaValoracion(Calendario calendario) {
        this.calendario = Objects.requireNonNull(calendario, "calendario");
    }

    public LocalDate calcular(LocalDate fechaRadicacion) {
        // Hasta el día de corte se valora el mismo día, aunque no sea hábil.
        if (fechaRadicacion.getDayOfMonth() <= DIA_CORTE) {
            return fechaRadicacion;
        }
        LocalDate candidata = fechaRadicacion.plusDays(1);
        while (!esHabil(candidata)) {
            candidata = candidata.plusDays(1);
        }
        return candidata;
    }

    private boolean esHabil(LocalDate fecha) {
        DayOfWeek dia = fecha.getDayOfWeek();
        boolean finDeSemana = dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY;
        return !finDeSemana && !calendario.esFestivo(fecha);
    }
}
