package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/** Calendario oficial de festivos. */
public interface CalendarioFestivos {

    /**
     * @throws CalendarioNoDisponibleException si el calendario no cubre el año de la fecha
     */
    boolean esFestivo(LocalDate fecha);
}
