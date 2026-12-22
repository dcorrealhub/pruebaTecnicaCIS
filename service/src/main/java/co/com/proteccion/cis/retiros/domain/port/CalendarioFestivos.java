package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/** Calendario usado para encontrar el siguiente día hábil (RN-14). */
public interface CalendarioFestivos {

    boolean esFestivo(LocalDate fecha);
}
