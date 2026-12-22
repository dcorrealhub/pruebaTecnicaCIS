package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/** Puerto: calendario de festivos nacionales (D-02). Sábados y domingos los resuelve el dominio. */
@FunctionalInterface
public interface CalendarioFestivos {

    boolean esFestivo(LocalDate fecha);
}
