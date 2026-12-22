package co.com.proteccion.cis.retiros.domain.model;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import co.com.proteccion.cis.retiros.domain.port.Calendario;

/** Calendario de producción (D-02). Falla de forma explícita fuera de los años que tiene cargados. */
public final class CalendarioFestivos implements Calendario {

    private final Set<LocalDate> festivos;
    private final Set<Integer> aniosCubiertos;

    public CalendarioFestivos(Set<LocalDate> festivos) {
        if (festivos.isEmpty()) {
            throw new IllegalArgumentException("El calendario no puede estar vacío");
        }
        this.festivos = Set.copyOf(festivos);
        this.aniosCubiertos = festivos.stream().map(LocalDate::getYear).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        if (!aniosCubiertos.contains(fecha.getYear())) {
            throw new CalendarioSinCoberturaException(fecha.getYear());
        }
        return festivos.contains(fecha);
    }
}
