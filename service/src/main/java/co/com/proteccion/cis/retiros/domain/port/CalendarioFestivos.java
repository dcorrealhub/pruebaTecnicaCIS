package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/** Calendario de festivos que usa la fecha de valoración. */
@FunctionalInterface
public interface CalendarioFestivos {

    boolean esFestivo(LocalDate fecha);
}
