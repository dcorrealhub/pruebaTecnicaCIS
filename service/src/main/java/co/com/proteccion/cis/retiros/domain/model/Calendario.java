package co.com.proteccion.cis.retiros.domain.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RN-11: decide si una fecha es hábil. Un año está cubierto si tiene festivos cargados; preguntar por
 * otro año falla, porque el legado siguió calculando con una tabla vencida sin avisar (ADR-0001).
 */
public final class Calendario {

    private final Set<LocalDate> festivos;
    private final Set<Integer> aniosCubiertos;

    public Calendario(Set<LocalDate> festivos) {
        this.festivos = Set.copyOf(festivos);
        this.aniosCubiertos = festivos.stream().map(LocalDate::getYear).collect(Collectors.toUnmodifiableSet());
    }

    public boolean esHabil(LocalDate fecha) {
        if (!aniosCubiertos.contains(fecha.getYear())) {
            throw new CalendarioNoDisponible(fecha.getYear());
        }
        DayOfWeek dia = fecha.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY && !festivos.contains(fecha);
    }
}
