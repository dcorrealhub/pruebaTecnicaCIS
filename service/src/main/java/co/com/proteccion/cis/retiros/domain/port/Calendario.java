package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/** Festivos que reconoce el cálculo de la fecha de valoración. Los fines de semana no son parte del calendario. */
@FunctionalInterface
public interface Calendario {

    boolean esFestivo(LocalDate fecha);
}
