package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/** Calendario oficial de festivos. */
@FunctionalInterface
public interface CalendarioFestivos {

    /**
     * Indica si la fecha es festiva.
     *
     * @throws co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException si no hay
     *     calendario para el año de la fecha
     */
    boolean esFestivo(LocalDate fecha);
}
