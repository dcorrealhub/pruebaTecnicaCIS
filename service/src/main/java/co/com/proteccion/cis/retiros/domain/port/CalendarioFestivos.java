package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import java.time.LocalDate;

public interface CalendarioFestivos {

    /**
     * @throws CalendarioNoDisponibleException si el año de la fecha no está cubierto por el calendario
     */
    boolean esFestivo(LocalDate fecha);
}
