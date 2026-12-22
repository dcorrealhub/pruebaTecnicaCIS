package co.com.proteccion.cis.retiros.domain.port;

import java.time.LocalDate;

/**
 * Puerto que el dominio necesita para saber si una fecha es festivo, sin saber de dónde
 * sale esa información (ver "Regla 8" en spec/spec.md).
 */
public interface CalendarioFestivosPort {

    boolean esFestivo(LocalDate fecha);
}
