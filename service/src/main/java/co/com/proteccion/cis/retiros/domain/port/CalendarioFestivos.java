package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/**
 * Calendario que indica qué fechas son festivas.
 */
@FunctionalInterface
public interface CalendarioFestivos {

    boolean esFestivo(LocalDate fecha);
}
