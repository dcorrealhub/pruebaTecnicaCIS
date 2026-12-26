package co.com.proteccion.cis.retiros.domain.model;

/** C-8: la fecha de valoración sería posterior al 9999-12-31, la última del RPG. */
public class FechaValoracionFueraDeRangoException extends RuntimeException {

    public FechaValoracionFueraDeRangoException() {
        super("La fecha de valoración supera el 9999-12-31.");
    }
}
