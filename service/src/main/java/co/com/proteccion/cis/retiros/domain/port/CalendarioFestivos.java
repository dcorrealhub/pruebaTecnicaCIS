package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/** Festivos que se saltan al buscar la fecha de valoración (RN-14). */
public interface CalendarioFestivos {

    boolean esFestivo(LocalDate fecha);
}
